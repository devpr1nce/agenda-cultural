package br.com.agendacultural.evento;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.catalogo.CategoriaRepository;
import br.com.agendacultural.config.FormatadorDatas;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.local.LocalService;
import br.com.agendacultural.shared.RecursoNaoEncontradoException;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.shared.SlugUtil;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventoService {

    private static final Set<StatusEvento> VISIVEIS_NO_DETALHE =
            EnumSet.of(StatusEvento.PUBLICADO, StatusEvento.CANCELADO, StatusEvento.ENCERRADO);
    private static final Set<StatusEvento> VISIVEIS_NO_LOCAL =
            EnumSet.of(StatusEvento.PUBLICADO, StatusEvento.CANCELADO);

    private final EventoRepository eventos;
    private final LocalService localService;
    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final FormatadorDatas datas;
    private final Clock clock;
    private final int tamanhoPagina;

    public EventoService(EventoRepository eventos, LocalService localService, CategoriaRepository categorias,
                         UsuarioRepository usuarios, FormatadorDatas datas, Clock clock,
                         @Value("${app.paginacao.tamanho}") int tamanhoPagina) {
        this.eventos = eventos;
        this.localService = localService;
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.datas = datas;
        this.clock = clock;
        this.tamanhoPagina = tamanhoPagina;
    }

    // ---------- área pública ----------

    public Page<Evento> buscarAgenda(EventoFiltro filtro) {
        return eventos.findAll(Specification.allOf(filtros(filtro)), porInicio(filtro.getPagina(), tamanhoPagina));
    }

    /** Os primeiros da agenda, sem os cancelados. */
    List<Evento> publicados(EventoFiltro filtro, int maximo) {
        List<Specification<Evento>> specs = filtros(filtro);
        specs.add(EventoSpecs.publicado());
        return eventos.findAll(Specification.allOf(specs), porInicio(0, maximo)).getContent();
    }

    List<Evento> publicadosComImagem(int maximo) {
        List<Specification<Evento>> specs = filtros(new EventoFiltro());
        specs.add(EventoSpecs.publicado());
        specs.add(EventoSpecs.comImagem());
        return eventos.findAll(Specification.allOf(specs), porInicio(0, maximo)).getContent();
    }

    /** Ordenação fixa: aceitar campo livre da URL abriria brecha. O id desempata, para nada se repetir entre páginas. */
    private static PageRequest porInicio(int pagina, int tamanho) {
        return PageRequest.of(pagina, tamanho, Sort.by("inicio", "id").ascending());
    }

    private List<Specification<Evento>> filtros(EventoFiltro filtro) {
        List<Specification<Evento>> specs = new ArrayList<>();
        specs.add(EventoSpecs.visivelNaAgenda());
        specs.add(especificacaoDoPeriodo(filtro.getPeriodo()));
        if (filtro.getCategoriaId() != null) {
            specs.add(EventoSpecs.daCategoria(filtro.getCategoriaId()));
        }
        if (filtro.getBairroId() != null) {
            specs.add(EventoSpecs.doBairro(filtro.getBairroId()));
        }
        if (filtro.isGratuito()) {
            specs.add(EventoSpecs.gratuito());
        }
        if (filtro.getPrecoMax() != null) {
            specs.add(EventoSpecs.precoAte(filtro.getPrecoMax()));
        }
        if (filtro.getQ() != null && !filtro.getQ().isBlank()) {
            specs.add(EventoSpecs.contendoTexto(filtro.getQ().trim()));
        }
        return specs;
    }

    Specification<Evento> especificacaoDoPeriodo(Periodo periodo) {
        LocalDate hoje = LocalDate.now(clock.withZone(datas.zona()));
        return switch (periodo) {
            case PROXIMOS -> EventoSpecs.terminaDepoisDe(clock.instant());
            case HOJE -> intervalo(hoje, hoje.plusDays(1));
            case AMANHA -> intervalo(hoje.plusDays(1), hoje.plusDays(2));
            case FIM_DE_SEMANA -> {
                LocalDate inicio = hoje.getDayOfWeek() == DayOfWeek.SUNDAY
                        ? hoje
                        : hoje.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
                LocalDate fim = hoje.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).plusDays(1);
                yield intervalo(inicio, fim);
            }
        };
    }

    private Specification<Evento> intervalo(LocalDate de, LocalDate ate) {
        // Mesmo no intervalo, não mostra o que já acabou.
        return EventoSpecs.noIntervalo(datas.inicioDoDia(de), datas.inicioDoDia(ate))
                .and(EventoSpecs.terminaDepoisDe(clock.instant()));
    }

    /** Mesma regra da agenda: com o local desativado, o link direto também sai do ar. */
    public Evento buscarPublicoPorSlug(String slug) {
        return eventos.findBySlugAndStatusInAndLocalAtivoTrue(slug, VISIVEIS_NO_DETALHE)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado"));
    }

    public List<Evento> proximosDoLocal(Long localId) {
        return eventos.findByLocalIdAndStatusInAndFimAfterOrderByInicioAsc(localId, VISIVEIS_NO_LOCAL, clock.instant());
    }

    // ---------- área do organizador ----------

    public List<Evento> listarDoUsuario(UsuarioLogado usuario) {
        return usuario.isAdmin()
                ? eventos.findAllByOrderByInicioDesc()
                : eventos.findByLocalOrganizadorIdOrderByInicioDesc(usuario.id());
    }

    public Evento buscarParaEdicao(Long id, UsuarioLogado usuario) {
        Evento evento = eventos.findWithRelacionamentosById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado"));
        if (!evento.podeSerEditadoPor(usuario)) {
            throw new AccessDeniedException("Este evento pertence a outro organizador");
        }
        return evento;
    }

    @Transactional
    public Evento criar(EventoForm form, UsuarioLogado usuario) {
        DadosEvento dados = converter(form, usuario);
        String slug = SlugUtil.unico(gerarSlug(form), eventos::existsBySlug);
        Evento evento = new Evento(usuarios.getReferenceById(usuario.id()), slug, dados);
        return eventos.save(evento);
    }

    @Transactional
    public Evento atualizar(Long id, EventoForm form, UsuarioLogado usuario) {
        Evento evento = buscarParaEdicao(id, usuario);
        // O slug não muda na edição: links já compartilhados continuam funcionando.
        evento.atualizar(converter(form, usuario), clock.instant());
        return evento;
    }

    @Transactional
    public void publicar(Long id, UsuarioLogado usuario) {
        buscarParaEdicao(id, usuario).publicar(clock.instant());
    }

    @Transactional
    public void cancelar(Long id, UsuarioLogado usuario) {
        buscarParaEdicao(id, usuario).cancelar();
    }

    /** Rascunho nunca foi público, então pode ser apagado de verdade. */
    @Transactional
    public void excluirRascunho(Long id, UsuarioLogado usuario) {
        Evento evento = buscarParaEdicao(id, usuario);
        if (!evento.isRascunho()) {
            throw new RegraNegocioException("Só rascunhos podem ser excluídos. Eventos publicados são cancelados.");
        }
        eventos.delete(evento);
    }

    // ---------- rotina automática ----------

    /** Regra 5: evento publicado cujo fim já passou vira ENCERRADO. Devolve quantos mudaram. */
    @Transactional
    public int encerrarPassados() {
        return eventos.encerrarTerminadosAte(clock.instant());
    }

    /** Regra 7: o slug nasce do título e da data, ex.: forro-do-bar-x-2026-12-27. */
    private String gerarSlug(EventoForm form) {
        return SlugUtil.gerar(form.getTitulo()) + "-" + form.getInicio().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public DadosEvento converter(EventoForm form, UsuarioLogado usuario) {
        // Regra 2: buscarParaEdicao confere a posse. Ninguém cria evento em local alheio.
        Local local = localService.buscarParaEdicao(form.getLocalId(), usuario);
        if (!local.isAtivo()) {
            throw new RegraNegocioException("Este local está desativado");
        }
        Categoria categoria = categorias.findById(form.getCategoriaId())
                .orElseThrow(() -> new RegraNegocioException("Categoria inválida"));
        return new DadosEvento(local, categoria, form.getTitulo(), form.getDescricao(),
                datas.paraInstante(form.getInicio()), datas.paraInstante(form.getFim()),
                form.isGratuito(), form.getPrecoMinimo(), form.getClassificacaoEtaria(),
                form.getImagemCapaUrl());
    }

    public EventoForm paraFormulario(Evento e) {
        EventoForm f = new EventoForm();
        f.setLocalId(e.getLocal().getId());
        f.setCategoriaId(e.getCategoria().getId());
        f.setTitulo(e.getTitulo());
        f.setDescricao(e.getDescricao());
        f.setInicio(datas.paraLocal(e.getInicio()));
        f.setFim(datas.paraLocal(e.getFim()));
        f.setGratuito(e.isGratuito());
        f.setPrecoMinimo(e.getPrecoMinimo());
        f.setClassificacaoEtaria(e.getClassificacaoEtaria());
        f.setImagemCapaUrl(e.getImagemCapaUrl());
        return f;
    }
}
