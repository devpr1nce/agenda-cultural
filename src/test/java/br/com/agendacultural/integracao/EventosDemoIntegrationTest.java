package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.agendacultural.config.EventosDemoDev;
import br.com.agendacultural.evento.EventoRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Perfil dev: os eventos fictícios entram ao iniciar e não se repetem a cada reinício. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Testcontainers(disabledWithoutDocker = true)
class EventosDemoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired EventosDemoDev demo;
    @Autowired EventoRepository eventos;
    @Autowired JdbcTemplate jdbc;

    @Test
    void reiniciarNaoDuplicaEventos() {
        long antes = eventos.count();
        demo.run(null);
        assertThat(antes).isPositive();
        assertThat(eventos.count()).isEqualTo(antes);
    }

    @Test
    void reconheceLocalDemoQueGanhouSufixoNoSlug() {
        // Acontece quando outro organizador já usava o nome: o slug vira galpao-27-2
        jdbc.update("UPDATE local SET slug = 'galpao-27-2' WHERE slug = 'galpao-27'");
        long antes = eventos.count();
        demo.run(null);
        assertThat(eventos.count()).isEqualTo(antes);
    }

    @Test
    void buscaSemAcentoEncontraEventoDemo() throws Exception {
        mvc.perform(get("/api/v1/eventos").param("q", "forro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[*].titulo").value(Matchers.hasItem("Forró no Quintal")));
    }

    @Test
    void localMostraOsProximosEventos() throws Exception {
        mvc.perform(get("/api/v1/locais/bar-meia-lua"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Jazz à Meia-Luz")));
    }

    @Test
    void capasSaoPublicas() throws Exception {
        mvc.perform(get("/img/eventos/forro.svg")).andExpect(status().isOk());
    }
}
