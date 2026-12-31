package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Percorre as telas com um PostgreSQL de verdade. O relógio é de mentira, para avançar semanas
 * em um instante, mas quem gera as novas datas é o próprio agendador.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "app.series.intervalo=PT0.2S")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
class SerieIntegrationTest {

    private static final Instant INICIO = Instant.parse("2026-12-20T15:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    static class RelogioAjustavel extends Clock {
        private volatile Instant agora = INICIO;

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return Clock.fixed(agora, zona); }
        @Override public Instant instant() { return agora; }
    }

    @TestConfiguration
    static class Configuracao {
        @Bean
        @Primary
        RelogioAjustavel relogioAjustavel() {
            return new RelogioAjustavel();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;
    @Autowired RelogioAjustavel relogio;

    UsuarioLogado dono;
    long localId;

    @BeforeEach
    void preparar() {
        jdbc.update("DELETE FROM evento");
        jdbc.update("DELETE FROM serie_evento");
        jdbc.update("DELETE FROM local");
        jdbc.update("DELETE FROM usuario");
        relogio.agora = INICIO;
        dono = UsuarioLogado.de(usuarios.save(new Usuario("Dono", "dono@teste.com", "x", Papel.ORGANIZADOR)));
        jdbc.update("""
                INSERT INTO local (organizador_id, bairro_id, nome, slug, endereco)
                VALUES (?, (SELECT min(id) FROM bairro), 'Bar', 'bar', 'Rua A')""", dono.id());
        localId = jdbc.queryForObject("SELECT id FROM local", Long.class);
    }

    @Test
    void criaRascunhoEPublicaTodasAsDatas() throws Exception {
        long serie = criarSerie("SEMANAL", "2027-12-31");
        assertThat(contar("status = 'RASCUNHO'")).isEqualTo(8);
        mvc.perform(get("/api/v1/eventos")).andExpect(content().string(not(containsString("forro-2026-12-24"))));

        // Publicar uma data solta deixaria a série pela metade.
        executar("/organizador/eventos/" + idDaData("2026-12-24") + "/publicar");
        assertThat(contar("status = 'PUBLICADO'")).isZero();

        executar("/organizador/series/" + serie + "/publicar");
        assertThat(contar("status = 'PUBLICADO'")).isEqualTo(8);
        // 20h em Maceió = 23h em UTC, e o horário gravado na série é o da cidade.
        assertThat(contar("data_prevista = '2026-12-24' AND inicio = '2026-12-24T23:00:00Z'"
                + " AND fim = '2026-12-25T02:00:00Z'")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT hora_inicio::text FROM serie_evento", String.class)).isEqualTo("20:00:00");
        mvc.perform(get("/api/v1/eventos")).andExpect(content().string(containsString("forro-2026-12-24")));
        mvc.perform(get("/api/v1/eventos/forro-2026-12-24"))
                .andExpect(jsonPath("$.repeticao.descricao").value("Semanal, quinta-feira às 20:00"))
                .andExpect(jsonPath("$.repeticao.ate").value("2027-12-31"));
        mvc.perform(get("/organizador/eventos").with(user(dono))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Encerrar série")));
    }

    @Test
    void remarcarECancelarUmaDataNaoMexeNasOutrasNemRecriaADataOriginal() throws Exception {
        publicarSerie("2027-12-31");
        long remarcada = idDaData("2026-12-24");

        mvc.perform(get("/organizador/eventos/" + remarcada + "/editar").with(user(dono)))
                .andExpect(content().string(containsString("As mudanças valem só para ela")))
                .andExpect(content().string(not(containsString("Repetir até"))));
        mvc.perform(formulario("/organizador/eventos/" + remarcada, "2026-12-25T21:00", "2026-12-25T23:00"))
                .andExpect(redirectedUrl("/organizador/eventos"));
        executar("/organizador/eventos/" + idDaData("2026-12-31") + "/cancelar");

        // Uma semana depois, a rotina cria só a data nova.
        relogio.agora = INICIO.plus(Duration.ofDays(7));
        esperarTotal(9);

        assertThat(contar("data_prevista = '2026-12-24'")).isEqualTo(1);
        assertThat(contar("data_prevista = '2027-02-18' AND status = 'PUBLICADO'")).isEqualTo(1);
        assertThat(contar("status = 'CANCELADO'")).isEqualTo(1);
        assertThat(contar("remarcado_de IS NOT NULL")).isEqualTo(1);
        mvc.perform(get("/api/v1/eventos/forro-2026-12-24"))
                .andExpect(jsonPath("$.remarcadoDe").value("2026-12-24T23:00:00Z"));
    }

    @Test
    void rascunhoExcluidoNaoVoltaAoPublicar() throws Exception {
        long serie = criarSerie("SEMANAL", "2027-12-31");
        executar("/organizador/eventos/" + idDaData("2026-12-31") + "/excluir");
        executar("/organizador/series/" + serie + "/publicar");
        assertThat(contar("true")).isEqualTo(7);
    }

    @Test
    void encerrarCancelaSoOFuturoEParaDeGerar() throws Exception {
        long serie = publicarSerie("2027-12-31");
        relogio.agora = Instant.parse("2026-12-24T23:30:00Z"); // a primeira data está acontecendo

        executar("/organizador/series/" + serie + "/encerrar");
        assertThat(contar("status = 'PUBLICADO' AND data_prevista = '2026-12-24'")).isEqualTo(1);
        assertThat(contar("status = 'CANCELADO'")).isGreaterThanOrEqualTo(7);

        long total = contar("true");
        relogio.agora = INICIO.plus(Duration.ofDays(60));
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> assertThat(contar("true")).isEqualTo(total));
    }

    @Test
    void aoVoltarDeUmaParadaPulaAsDatasQuePassaram() throws Exception {
        publicarSerie("2027-12-31");
        jdbc.update("UPDATE local SET ativo = false");
        relogio.agora = Instant.parse("2027-04-01T15:00:00Z");
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> assertThat(contar("true")).isEqualTo(8));

        jdbc.update("UPDATE local SET ativo = true");
        esperarTotal(16);
        assertThat(contar("data_prevista BETWEEN '2027-02-12' AND '2027-03-31'")).isZero();
        assertThat(contar("data_prevista = '2027-04-01'")).isEqualTo(1);
    }

    @Test
    void soExcluiSerieEmRascunho() throws Exception {
        long publicada = publicarSerie("2027-12-31");
        executar("/organizador/series/" + publicada + "/excluir");
        assertThat(contar("true")).isEqualTo(8);

        jdbc.update("DELETE FROM evento");
        jdbc.update("DELETE FROM serie_evento");
        executar("/organizador/series/" + criarSerie("QUINZENAL", "2027-12-31") + "/excluir");
        assertThat(contar("true")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM serie_evento", Long.class)).isZero();
    }

    @Test
    void outroOrganizadorNaoMexeNaSerie() throws Exception {
        long serie = publicarSerie("2027-12-31");
        UsuarioLogado intruso = UsuarioLogado.de(
                usuarios.save(new Usuario("Intruso", "intruso@teste.com", "x", Papel.ORGANIZADOR)));

        mvc.perform(post("/organizador/series/" + serie + "/encerrar").with(user(intruso)).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(contar("status = 'PUBLICADO'")).isEqualTo(8);
    }

    @Test
    void formularioMostraOErroDaSerieEMantemOPreenchimento() throws Exception {
        mvc.perform(formulario("/organizador/eventos", "2026-12-24T20:00", "2026-12-24T23:00")
                        .param("repetir", "SEMANAL"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Informe até quando o evento se repete")))
                .andExpect(content().string(containsString("selected=\"selected\">Semanal")));
        assertThat(contar("true")).isZero();
    }

    private long publicarSerie(String ate) throws Exception {
        long id = criarSerie("SEMANAL", ate);
        executar("/organizador/series/" + id + "/publicar");
        return id;
    }

    private long criarSerie(String frequencia, String ate) throws Exception {
        mvc.perform(formulario("/organizador/eventos", "2026-12-24T20:00", "2026-12-24T23:00")
                        .param("repetir", frequencia).param("repetirAte", ate))
                .andExpect(redirectedUrl("/organizador/eventos"));
        return jdbc.queryForObject("SELECT max(id) FROM serie_evento", Long.class);
    }

    private MockHttpServletRequestBuilder formulario(String url, String inicio, String fim) {
        return post(url).with(user(dono)).with(csrf())
                .param("titulo", "Forró").param("localId", "" + localId)
                .param("categoriaId", "" + jdbc.queryForObject("SELECT min(id) FROM categoria", Long.class))
                .param("inicio", inicio).param("fim", fim)
                .param("precoMinimo", "20").param("classificacaoEtaria", "LIVRE");
    }

    private void executar(String url) throws Exception {
        mvc.perform(post(url).with(user(dono)).with(csrf())).andExpect(redirectedUrl("/organizador/eventos"));
    }

    private long idDaData(String data) {
        return jdbc.queryForObject("SELECT id FROM evento WHERE data_prevista = ?::date", Long.class, data);
    }

    private long contar(String condicao) {
        return jdbc.queryForObject("SELECT count(*) FROM evento WHERE " + condicao, Long.class);
    }

    private void esperarTotal(long total) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(contar("true")).isEqualTo(total));
    }
}
