package br.com.agendacultural.evento;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import br.com.agendacultural.config.FormatadorDatas;
import br.com.agendacultural.shared.RecursoNaoEncontradoException;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.shared.SlugUtil;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SerieService {

    private final SerieEventoRepository series;
    private final EventoRepository eventos;
    private final EventoService eventoService;
    private final UsuarioRepository usuarios;
    private final FormatadorDatas datas;
    private final Clock clock;

    public SerieService(SerieEventoRepository series, EventoRepository eventos, EventoService eventoService,
                        UsuarioRepository usuarios, FormatadorDatas datas, Clock clock) {
        this.series = series;
        this.eventos = eventos;
        this.eventoService = eventoService;
        this.usuarios = usuarios;
        this.datas = datas;
        this.clock = clock;
    }

    public List<SerieEvento> listarDoUsuario(UsuarioLogado usuario) {
        return usuario.isAdmin()
                ? series.findAllByOrderByTituloAscIdAsc()
                : series.findByLocalOrganizadorIdOrderByTituloAscIdAsc(usuario.id());
    }

    /** Cria a série e as datas das primeiras semanas, tudo como rascunho. */
    @Transactional
    public SerieEvento criar(EventoForm form, UsuarioLogado usuario) {
        // converter confere a posse do local, igual a um evento comum.
        DadosEvento base = eventoService.converter(form, usuario);
        SerieEvento serie = series.save(new SerieEvento(usuarios.getReferenceById(usuario.id()), base,
                form.getRepetir(), form.getInicio(), form.getRepetirAte(), clock.instant()));
        gerarDatas(serie);
        return serie;
    }

    /** Publica todas as datas futuras de uma vez. */
    @Transactional
    public void publicar(Long id, UsuarioLogado usuario) {
        SerieEvento serie = buscarParaEdicao(id, usuario);
        serie.publicar();
        Instant agora = clock.instant();
        // Datas que passaram enquanto a série era rascunho continuam rascunho.
        List<Evento> futuros = eventos.findBySerieIdOrderByInicioAsc(id).stream()
                .filter(Evento::isRascunho)
                .filter(e -> e.getInicio().isAfter(agora))
                .toList();
        futuros.forEach(e -> e.publicar(agora));
        int geradas = gerarDatas(serie);
        if (futuros.isEmpty() && geradas == 0) {
            throw new RegraNegocioException("Esta série não tem mais datas futuras");
        }
    }

    /** Cancela o que ainda não começou e para de gerar. A data em andamento segue até o fim. */
    @Transactional
    public void encerrar(Long id, UsuarioLogado usuario) {
        SerieEvento serie = buscarParaEdicao(id, usuario);
        serie.encerrar();
        Instant agora = clock.instant();
        for (Evento evento : eventos.findBySerieIdOrderByInicioAsc(id)) {
            if (evento.isRascunho()) {
                eventos.delete(evento);
            } else if (evento.getStatus() == StatusEvento.PUBLICADO && evento.getInicio().isAfter(agora)) {
                evento.cancelar();
            }
        }
    }

    /** Série em rascunho nunca foi pública, então pode ser apagada com as suas datas. */
    @Transactional
    public void excluirRascunho(Long id, UsuarioLogado usuario) {
        SerieEvento serie = buscarParaEdicao(id, usuario);
        if (!serie.isRascunho()) {
            throw new RegraNegocioException("Só séries em rascunho podem ser excluídas. Séries publicadas são encerradas.");
        }
        eventos.deleteAll(eventos.findBySerieIdOrderByInicioAsc(id));
        series.delete(serie);
    }

    // ---------- rotina automática ----------

    public List<Long> idsACompletar() {
        return series.buscarIdsACompletar(hoje().plusWeeks(SerieEvento.SEMANAS_GERADAS));
    }

    /** Regra 6: mantém geradas as datas das próximas 8 semanas. Devolve quantas criou. */
    @Transactional
    public int completar(Long id) {
        // Entre a listagem e o bloqueio, o organizador pode ter encerrado a série.
        return series.buscarComBloqueio(id).filter(SerieEvento::isPublicada).map(this::gerarDatas).orElse(0);
    }

    private int gerarDatas(SerieEvento serie) {
        Instant agora = clock.instant();
        int geradas = 0;
        for (LocalDate data : serie.avancar(hoje())) {
            // O horário da cidade se repete; a conversão para UTC é feita data a data.
            Instant inicio = datas.paraInstante(data.atTime(serie.getHoraInicio()));
            if (!inicio.isAfter(agora)) {
                continue; // passou enquanto a aplicação ou o local estava parado
            }
            String slug = SlugUtil.unico(SlugUtil.gerar(serie.getTitulo()) + "-" + data, eventos::existsBySlug);
            Evento evento = new Evento(serie, data, slug, serie.dadosPara(inicio));
            if (serie.isPublicada()) {
                evento.publicar(agora);
            }
            eventos.save(evento);
            geradas++;
        }
        return geradas;
    }

    private LocalDate hoje() {
        return LocalDate.now(clock.withZone(datas.zona()));
    }

    private SerieEvento buscarParaEdicao(Long id, UsuarioLogado usuario) {
        SerieEvento serie = series.buscarComBloqueio(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Série não encontrada"));
        if (!serie.podeSerEditadaPor(usuario)) {
            throw new AccessDeniedException("Esta série pertence a outro organizador");
        }
        return serie;
    }
}
