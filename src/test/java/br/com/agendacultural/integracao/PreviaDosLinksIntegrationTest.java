package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** O que o WhatsApp e os buscadores leem de cada link, com os eventos de demonstração. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class PreviaDosLinksIntegrationTest {

    private static final Path IMAGENS = Path.of("src/main/resources/static/img");

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void eventoMostraTituloQuandoOndeEAPropriaIlustracao() throws Exception {
        String slug = jdbc.queryForObject("SELECT slug FROM evento WHERE titulo = 'Forró no Quintal' ORDER BY inicio LIMIT 1", String.class);
        String pagina = abrir("/eventos/" + slug);
        assertThat(pagina).containsOnlyOnce("<title>").contains("<title>Forró no Quintal · Agenda Cultural</title>");
        assertThat(meta(pagina, "og:title")).isEqualTo("Forró no Quintal");
        assertThat(meta(pagina, "og:description")).containsPattern("às \\d\\d:\\d\\d, Quintal da Sanfona, Jatiúca\\. ");
        assertThat(meta(pagina, "og:image")).isEqualTo("http://localhost/img/previa/forro.png");
        assertThat(meta(pagina, "og:url")).isEqualTo("http://localhost/eventos/" + slug);
        mvc.perform(get("/img/previa/forro.png")).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "nula", value = {
            "nula, http://localhost/img/previa/agenda-cultural.png",
            "/img/eventos/nao-existe.svg, http://localhost/img/previa/agenda-cultural.png",
            "https://fotos.exemplo/capa.svg, http://localhost/img/previa/agenda-cultural.png",
            "https://fotos.exemplo/capa.jpg?a=1&b=2, https://fotos.exemplo/capa.jpg?a=1&amp;b=2"})
    void imagemQueNaoServeDaLugarADoSite(String capa, String esperada) throws Exception {
        jdbc.update("UPDATE evento SET imagem_capa_url = ?", capa);
        assertThat(meta(abrir(umEvento()), "og:image")).isEqualTo(esperada);
    }

    @Test
    void textoDoOrganizadorNaoViraHtml() throws Exception {
        jdbc.update("UPDATE evento SET titulo = ?, descricao = ?", "\"><script>alert(1)</script>", "Linha 1\n\"aspas\" " + "palavra ".repeat(100));
        String pagina = abrir(umEvento());
        assertThat(pagina).doesNotContain("<script>alert").contains("&lt;script&gt;");
        assertThat(meta(pagina, "og:description")).contains("Linha 1 &quot;aspas&quot;").endsWith("palavra…").hasSizeLessThan(230);
    }

    @Test
    void canceladoAvisaNaPrevia() throws Exception {
        String slug = jdbc.queryForObject("SELECT slug FROM evento WHERE status = 'CANCELADO' LIMIT 1", String.class);
        assertThat(meta(abrir("/eventos/" + slug), "og:description")).startsWith("Evento cancelado. ");
    }

    @Test
    void agendaELocais() throws Exception {
        assertThat(meta(abrir("/eventos?periodo=HOJE"), "og:title")).isEqualTo("O que fazer em Maceió");
        assertThat(meta(abrir("/eventos?periodo=HOJE"), "og:url")).isEqualTo("http://localhost/eventos");
        assertThat(meta(abrir("/locais"), "og:title")).isEqualTo("Locais");
        String local = abrir("/locais/bar-meia-lua");
        assertThat(meta(local, "og:title")).isEqualTo("Bar Meia-Lua");
        assertThat(meta(local, "og:description")).startsWith("Travessa do Mercado, 45, Centro. ");
    }

    @Test
    void oQueNaoEstaVisivelResponde404() throws Exception {
        String rascunho = jdbc.queryForObject("SELECT slug FROM evento WHERE status = 'RASCUNHO' LIMIT 1", String.class);
        for (String url : List.of("/eventos/" + rascunho, "/eventos/nao-existe", "/locais/nao-existe")) {
            mvc.perform(get(url)).andExpect(status().isNotFound());
        }
    }

    /** Se este teste falhar por falta de um arquivo, rode "npm run previas" na pasta frontend. */
    @Test
    void todaIlustracaoTemPreviaDoTamanhoCerto() throws Exception {
        List<Path> ilustracoes;
        try (var arquivos = Files.list(IMAGENS.resolve("eventos"))) {
            ilustracoes = arquivos.filter(p -> p.toString().endsWith(".svg")).toList();
        }
        assertThat(ilustracoes).isNotEmpty().allSatisfy(svg -> {
            Path png = IMAGENS.resolve("previa").resolve(svg.getFileName().toString().replace(".svg", ".png"));
            assertThat(png).exists();
            var imagem = ImageIO.read(png.toFile());
            assertThat(imagem.getWidth()).isEqualTo(1200);
            assertThat(imagem.getHeight()).isEqualTo(630);
            assertThat(Files.size(png)).as("o WhatsApp ignora imagens pesadas").isLessThan(300_000);
        });
        assertThat(IMAGENS.resolve("previa/agenda-cultural.png")).exists();
    }

    private String umEvento() {
        return "/eventos/" + jdbc.queryForObject("SELECT slug FROM evento WHERE status = 'PUBLICADO' LIMIT 1", String.class);
    }

    private String abrir(String url) throws Exception {
        return mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String meta(String pagina, String nome) {
        var m = Pattern.compile("property=\"" + nome + "\" content=\"([^\"]*)\"").matcher(pagina);
        assertThat(m.find()).as(nome).isTrue();
        return m.group(1);
    }
}
