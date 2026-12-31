package br.com.agendacultural.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.agendacultural.catalogo.Bairro;
import br.com.agendacultural.catalogo.BairroService;
import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.catalogo.CategoriaRepository;
import br.com.agendacultural.evento.ClassificacaoEtaria;
import br.com.agendacultural.evento.Evento;
import br.com.agendacultural.evento.EventoForm;
import br.com.agendacultural.evento.EventoRepository;
import br.com.agendacultural.evento.EventoService;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.local.LocalForm;
import br.com.agendacultural.local.LocalService;
import br.com.agendacultural.shared.SlugUtil;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Só no perfil dev: preenche a agenda com locais e eventos FICTÍCIOS.
 *
 * As datas são calculadas a partir de hoje, e cada evento que já passou é recriado
 * ao reiniciar a aplicação. Assim a demonstração nunca aparece vazia.
 * Usamos os services (e não INSERT direto) para os dados passarem pelas regras de negócio.
 */
@Component
@Profile("dev")
@Order(2) // depois do DadosDemoDev (organizador) e do ImportadorBairros (bairros)
@ConditionalOnProperty("app.dev.criar-eventos-demo")
public class EventosDemoDev implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EventosDemoDev.class);
    private static final String ORGANIZADOR = "organizador@agenda.local";

    private enum Situacao { PUBLICADO, CANCELADO, RASCUNHO }

    private record LocalDemo(String nome, String bairro, String endereco, String descricao) {
    }

    /** Primeira data possível e de quantos em quantos dias tentar de novo se o horário já passou. */
    private record Quando(Function<LocalDate, LocalDate> data, int passo) {
        static Quando emDias(int dias) {
            return new Quando(hoje -> hoje.plusDays(dias), 1);
        }

        static Quando proximo(DayOfWeek dia) {
            return new Quando(hoje -> hoje.with(TemporalAdjusters.nextOrSame(dia)), 7);
        }

        static Quando semanaSeguinte(DayOfWeek dia) {
            return new Quando(hoje -> hoje.with(TemporalAdjusters.nextOrSame(dia)).plusWeeks(1), 7);
        }
    }

    /** Preço null = entrada gratuita. */
    private record EventoDemo(String titulo, String local, String categoria, Quando quando, String hora,
                              int duracaoHoras, String preco, ClassificacaoEtaria classificacao,
                              String capa, Situacao situacao, String descricao) {
    }

    private static final List<LocalDemo> LOCAIS = List.of(
            new LocalDemo("Quintal da Sanfona", "Jatiúca", "Rua das Palmeiras, 120",
                    "Quintal coberto, chão de cimento queimado e pista de dança. Forró e samba toda semana."),
            new LocalDemo("Bar Meia-Lua", "Centro", "Travessa do Mercado, 45",
                    "Bar pequeno com palco de esquina. Jazz, choro e petiscos até tarde."),
            new LocalDemo("Teatro da Estação", "Centro", "Praça da Estação, 1",
                    "Antiga estação de trem transformada em teatro de 180 lugares."),
            new LocalDemo("Galpão 27", "Jaraguá", "Avenida das Oficinas, 270",
                    "Galpão industrial para shows, festas e feiras."),
            new LocalDemo("Galeria Beco Azul", "Farol", "Beco Azul, 8",
                    "Galeria independente dedicada a fotografia e gravura."),
            new LocalDemo("Cozinha Quatro Bocas", "Pajuçara", "Rua do Pomar, 310",
                    "Restaurante e escola de cozinha com mesas compartilhadas."),
            new LocalDemo("Rancho da Lagoa", "Pontal da Barra", "Rua das Rendeiras, 52",
                    "Mesas de madeira na beira da lagoa Mundaú, entre as lojas de renda filé."));

    private static final List<EventoDemo> EVENTOS = List.of(
            new EventoDemo("Esquenta de Frevo", "Galpão 27", "musica-ao-vivo",
                    Quando.emDias(0), "19:00", 4, null, ClassificacaoEtaria.LIVRE,
                    "frevo", Situacao.PUBLICADO,
                    "Orquestra de metais no ritmo das ladeiras de Olinda, com aula de passo às 19h. Traga sua sombrinha."),
            new EventoDemo("Encontro dos Bonecos Gigantes", "Galpão 27", "festa",
                    Quando.proximo(DayOfWeek.SATURDAY), "16:00", 5, null, ClassificacaoEtaria.LIVRE,
                    "bonecos", Situacao.PUBLICADO,
                    "Bonecos no estilo de Olinda saem do galpão e desfilam pelas ruas de Jaraguá, puxados por uma orquestra de frevo."),
            new EventoDemo("Guerreiro Alagoano na Praça", "Teatro da Estação", "teatro",
                    Quando.proximo(DayOfWeek.FRIDAY), "17:00", 2, null, ClassificacaoEtaria.LIVRE,
                    "guerreiro", Situacao.PUBLICADO,
                    "Mestres e brincantes apresentam o folguedo alagoano, com chapéus em forma de igreja, espelhos e fitas."),
            new EventoDemo("Sururu na Beira da Lagoa", "Rancho da Lagoa", "gastronomia",
                    Quando.proximo(DayOfWeek.SUNDAY), "12:00", 4, "38.00", ClassificacaoEtaria.LIVRE,
                    "sururu", Situacao.PUBLICADO,
                    "Sururu de capote, caldinho e pirão servidos na panela de barro, com vista para a lagoa Mundaú."),
            new EventoDemo("Forró no Quintal", "Quintal da Sanfona", "musica-ao-vivo",
                    Quando.proximo(DayOfWeek.SATURDAY), "20:00", 5, "25.00", ClassificacaoEtaria.DEZESSEIS,
                    "forro", Situacao.PUBLICADO,
                    "Trio de sanfona, zabumba e triângulo até a madrugada.\n\nÀs 19h tem aula de forró para iniciantes, incluída no ingresso. Vá de sapato confortável."),
            new EventoDemo("Jazz à Meia-Luz", "Bar Meia-Lua", "musica-ao-vivo",
                    Quando.emDias(0), "21:00", 3, "35.00", ClassificacaoEtaria.DEZOITO,
                    "jazz", Situacao.PUBLICADO,
                    "Piano, contrabaixo e bateria tocam clássicos do jazz e da bossa nova em dois blocos de uma hora."),
            new EventoDemo("Feira de Sabores do Bairro", "Cozinha Quatro Bocas", "gastronomia",
                    Quando.emDias(0), "18:00", 5, null, ClassificacaoEtaria.LIVRE,
                    "feira", Situacao.PUBLICADO,
                    "Doze cozinheiras e cozinheiros da região servem pratos de até R$ 25. Entrada livre, com opções vegetarianas."),
            new EventoDemo("Microfone Aberto de Comédia", "Bar Meia-Lua", "stand-up",
                    Quando.emDias(1), "20:30", 2, null, ClassificacaoEtaria.DEZESSEIS,
                    "microfone-aberto", Situacao.PUBLICADO,
                    "Dez comediantes, cinco minutos para cada um. Quem quiser se apresentar faz a inscrição na hora."),
            new EventoDemo("A Última Plateia", "Teatro da Estação", "teatro",
                    Quando.proximo(DayOfWeek.FRIDAY), "20:00", 2, "40.00", ClassificacaoEtaria.CATORZE,
                    "teatro", Situacao.PUBLICADO,
                    "Na noite em que o teatro vai fechar, dois atores rivais precisam dividir o mesmo camarim. Comédia dramática em um ato."),
            new EventoDemo("Olhares da Cidade", "Galeria Beco Azul", "exposicao",
                    Quando.emDias(1), "10:00", 24 * 21, null, ClassificacaoEtaria.LIVRE,
                    "fotografia", Situacao.PUBLICADO,
                    "Sessenta fotografias feitas por moradores mostram Maceió antes das oito da manhã. Visitação das 10h às 18h."),
            new EventoDemo("Roda de Samba da Praça", "Quintal da Sanfona", "musica-ao-vivo",
                    Quando.proximo(DayOfWeek.SUNDAY), "15:00", 5, null, ClassificacaoEtaria.LIVRE,
                    "samba", Situacao.PUBLICADO,
                    "Roda aberta: traga seu instrumento e sente perto. Feijoada vendida à parte."),
            new EventoDemo("Baile do Globo", "Galpão 27", "festa",
                    Quando.proximo(DayOfWeek.SATURDAY), "22:00", 6, "50.00", ClassificacaoEtaria.DEZOITO,
                    "festa", Situacao.PUBLICADO,
                    "Disco, funk dos anos 70 e música brasileira para dançar. Desconto para quem for fantasiado."),
            new EventoDemo("O Sol que Perdeu a Hora", "Teatro da Estação", "teatro",
                    Quando.proximo(DayOfWeek.SUNDAY), "11:00", 1, "20.00", ClassificacaoEtaria.LIVRE,
                    "infantil", Situacao.PUBLICADO,
                    "Teatro de bonecos para crianças a partir de 3 anos. O Sol dorme demais e a cidade inteira precisa acordá-lo."),
            new EventoDemo("Rindo de Nervoso", "Teatro da Estação", "stand-up",
                    Quando.proximo(DayOfWeek.THURSDAY), "21:00", 2, "30.00", ClassificacaoEtaria.DEZESSEIS,
                    "standup", Situacao.PUBLICADO,
                    "Uma hora de stand-up sobre boletos, família e grupos de mensagem."),
            new EventoDemo("Café, Bolo e Prosa", "Cozinha Quatro Bocas", "gastronomia",
                    Quando.proximo(DayOfWeek.SATURDAY), "09:00", 3, "28.00", ClassificacaoEtaria.LIVRE,
                    "cafe", Situacao.PUBLICADO,
                    "Degustação de quatro cafés coados na hora, acompanhados de bolos de receita de família."),
            new EventoDemo("Noite do Rock Autoral", "Galpão 27", "musica-ao-vivo",
                    Quando.semanaSeguinte(DayOfWeek.FRIDAY), "20:00", 4, "30.00", ClassificacaoEtaria.DEZESSEIS,
                    "rock", Situacao.PUBLICADO,
                    "Quatro bandas independentes, só música própria. Parte da bilheteria vai para os estúdios do bairro."),
            new EventoDemo("Sertão Gravado", "Galeria Beco Azul", "exposicao",
                    Quando.proximo(DayOfWeek.WEDNESDAY), "10:00", 24 * 30, null, ClassificacaoEtaria.LIVRE,
                    "cordel", Situacao.PUBLICADO,
                    "Xilogravuras de cordel na tradição de Pernambuco e Alagoas. Aos sábados, oficina gratuita de gravura às 14h."),
            new EventoDemo("Choro de Fim de Tarde", "Bar Meia-Lua", "musica-ao-vivo",
                    Quando.semanaSeguinte(DayOfWeek.WEDNESDAY), "18:00", 3, null, ClassificacaoEtaria.LIVRE,
                    "choro", Situacao.PUBLICADO,
                    "Violão de sete cordas, flauta e cavaquinho na calçada. Se chover, a roda vai para dentro."),
            new EventoDemo("Só no Vinil", "Galpão 27", "festa",
                    Quando.semanaSeguinte(DayOfWeek.SATURDAY), "21:00", 6, "35.00", ClassificacaoEtaria.DEZOITO,
                    "vinil", Situacao.PUBLICADO,
                    "Três DJs, nenhum computador. Soul, samba-rock e hip-hop direto dos discos."),
            new EventoDemo("Festival de Cerveja Artesanal", "Galpão 27", "gastronomia",
                    Quando.semanaSeguinte(DayOfWeek.SUNDAY), "14:00", 7, "45.00", ClassificacaoEtaria.DEZOITO,
                    "cerveja", Situacao.CANCELADO,
                    "Quinze cervejarias da região, copo incluso no ingresso."),
            new EventoDemo("Monólogo da Cadeira Vazia", "Teatro da Estação", "teatro",
                    Quando.semanaSeguinte(DayOfWeek.THURSDAY), "20:00", 1, "30.00", ClassificacaoEtaria.DOZE,
                    "monologo", Situacao.RASCUNHO,
                    "Uma atriz, uma cadeira e a conversa que nunca aconteceu."));

    private final LocalService localService;
    private final EventoService eventoService;
    private final EventoRepository eventos;
    private final BairroService bairros;
    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final FormatadorDatas datas;
    private final Clock clock;

    public EventosDemoDev(LocalService localService, EventoService eventoService, EventoRepository eventos,
                          BairroService bairros, CategoriaRepository categorias, UsuarioRepository usuarios,
                          FormatadorDatas datas, Clock clock) {
        this.localService = localService;
        this.eventoService = eventoService;
        this.eventos = eventos;
        this.bairros = bairros;
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.datas = datas;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        usuarios.findByEmailIgnoreCase(ORGANIZADOR).map(UsuarioLogado::de).ifPresent(this::preencher);
    }

    private void preencher(UsuarioLogado organizador) {
        List<Bairro> todosBairros = bairros.daCidadeAtual();
        if (todosBairros.isEmpty()) {
            log.warn("A cidade configurada não tem bairros: eventos de demonstração não foram criados");
            return;
        }
        Map<String, Local> locais = garantirLocais(organizador, todosBairros);
        Map<String, Long> idsCategoria = categorias.findAll().stream()
                .collect(Collectors.toMap(Categoria::getSlug, Categoria::getId));
        Instant agora = clock.instant();

        int criados = 0;
        for (EventoDemo demo : EVENTOS) {
            Local local = locais.get(demo.local());
            Long categoriaId = idsCategoria.get(demo.categoria());
            // Respeita o que foi mudado pela tela: não recria nada em local desativado.
            if (!local.isAtivo() || categoriaId == null
                    || eventos.existsByLocalIdAndTituloAndFimAfter(local.getId(), demo.titulo(), agora)) {
                continue;
            }
            criar(demo, local, categoriaId, organizador);
            criados++;
        }
        if (criados > 0) {
            log.info("Eventos de demonstração criados: {}", criados);
        }
    }

    private Map<String, Local> garantirLocais(UsuarioLogado organizador, List<Bairro> todosBairros) {
        List<Local> existentes = localService.listarDoUsuario(organizador);
        return LOCAIS.stream().collect(Collectors.toMap(LocalDemo::nome, demo -> {
            // Pelo slug, que não muda quando o local é renomeado na tela. O sufixo numérico
            // aparece quando outro organizador já usava o mesmo nome (ex.: galpao-27-2).
            String slug = SlugUtil.gerar(demo.nome()) + "(-\\d+)?";
            return existentes.stream().filter(l -> l.getSlug().matches(slug)).findFirst()
                    .orElseGet(() -> localService.criar(formulario(demo, todosBairros), organizador));
        }));
    }

    private static LocalForm formulario(LocalDemo demo, List<Bairro> todosBairros) {
        // Se os bairros forem trocados pelos da sua cidade, usa o primeiro da lista.
        Bairro bairro = todosBairros.stream().filter(b -> b.getNome().equals(demo.bairro())).findFirst()
                .orElseGet(todosBairros::getFirst);
        LocalForm form = new LocalForm();
        form.setNome(demo.nome());
        form.setBairroId(bairro.getId());
        form.setEndereco(demo.endereco());
        form.setDescricao(demo.descricao());
        return form;
    }

    private void criar(EventoDemo demo, Local local, Long categoriaId, UsuarioLogado organizador) {
        LocalDateTime inicio = proximaData(demo);
        EventoForm form = new EventoForm();
        form.setLocalId(local.getId());
        form.setCategoriaId(categoriaId);
        form.setTitulo(demo.titulo());
        form.setDescricao(demo.descricao());
        form.setInicio(inicio);
        form.setFim(inicio.plusHours(demo.duracaoHoras()));
        form.setGratuito(demo.preco() == null);
        form.setPrecoMinimo(demo.preco() == null ? null : new BigDecimal(demo.preco()));
        form.setClassificacaoEtaria(demo.classificacao());
        form.setImagemCapaUrl("/img/eventos/" + demo.capa() + ".svg");

        Evento evento = eventoService.criar(form, organizador);
        if (demo.situacao() != Situacao.RASCUNHO) {
            eventoService.publicar(evento.getId(), organizador);
        }
        if (demo.situacao() == Situacao.CANCELADO) {
            eventoService.cancelar(evento.getId(), organizador);
        }
    }

    /** Só dá para publicar evento futuro: se o horário de hoje já passou, avança para a próxima data. */
    private LocalDateTime proximaData(EventoDemo demo) {
        LocalDateTime agora = datas.paraLocal(clock.instant());
        LocalDateTime inicio = demo.quando().data().apply(agora.toLocalDate()).atTime(LocalTime.parse(demo.hora()));
        while (!inicio.isAfter(agora)) {
            inicio = inicio.plusDays(demo.quando().passo());
        }
        return inicio;
    }
}
