package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Ninguém chama o encerramento aqui: com o intervalo curto, quem muda o status é o próprio
 * agendador. Assim o teste também quebra se o @EnableScheduling for removido.
 *
 * O @DirtiesContext para o agendador no fim da classe. O @Testcontainers vem primeiro para o
 * banco só ser desligado depois disso; senão o agendador ficaria tentando um banco que já caiu.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "app.encerramento.intervalo=PT0.2S")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
class EncerramentoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void prepararLocal() {
        jdbc.update("DELETE FROM evento");
        jdbc.update("DELETE FROM local");
        jdbc.update("DELETE FROM usuario");
        jdbc.update("INSERT INTO usuario (nome, email, senha_hash, papel) VALUES ('Org', 'org@teste.com', 'x', 'ORGANIZADOR')");
        jdbc.update("""
                INSERT INTO local (organizador_id, bairro_id, nome, slug, endereco)
                SELECT u.id, (SELECT min(id) FROM bairro), 'Bar', 'bar', 'Rua A' FROM usuario u""");
    }

    @Test
    void encerraSoOsPublicadosQueJaTerminaram() {
        // INSERT direto porque a aplicação, de propósito, não deixa publicar evento passado.
        // O publicado passado entra por último: quando ele mudar, os outros já foram avaliados.
        inserir("rascunho-passado", "RASCUNHO", -1);
        inserir("cancelado-passado", "CANCELADO", -1);
        inserir("publicado-em-andamento", "PUBLICADO", 1);
        inserir("publicado-passado", "PUBLICADO", -1);

        esperarStatus("publicado-passado", "ENCERRADO");

        assertThat(statusDe("rascunho-passado")).isEqualTo("RASCUNHO");
        assertThat(statusDe("cancelado-passado")).isEqualTo("CANCELADO");
        assertThat(statusDe("publicado-em-andamento")).isEqualTo("PUBLICADO");
        assertThat(jdbc.queryForObject(
                "SELECT atualizado_em > criado_em FROM evento WHERE slug = 'publicado-passado'", Boolean.class)).isTrue();
    }

    @Test
    void encerradoSaiDaAgendaMasOLinkContinuaAbrindo() throws Exception {
        inserir("show-de-ontem", "PUBLICADO", -1);
        esperarStatus("show-de-ontem", "ENCERRADO");

        mvc.perform(get("/api/v1/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.not(Matchers.containsString("show-de-ontem"))));
        mvc.perform(get("/eventos/show-de-ontem"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Este evento já aconteceu")));
        mvc.perform(get("/api/v1/eventos/show-de-ontem"))
                .andExpect(content().string(Matchers.containsString("ENCERRADO")));
    }

    /** Começou há 3 horas e termina daqui a N horas (negativo = já terminou). */
    private void inserir(String slug, String status, int horasAteOFim) {
        jdbc.update("""
                INSERT INTO evento (titulo, slug, local_id, categoria_id, inicio, fim, gratuito, status,
                                    criado_por, criado_em, atualizado_em)
                SELECT ?, ?, l.id, (SELECT min(id) FROM categoria), now() - interval '3 hours',
                       now() + make_interval(hours => ?), true, ?, l.organizador_id,
                       now() - interval '1 day', now() - interval '1 day'
                  FROM local l""", slug, slug, horasAteOFim, status);
    }

    private void esperarStatus(String slug, String esperado) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(statusDe(slug)).isEqualTo(esperado));
    }

    private String statusDe(String slug) {
        return jdbc.queryForObject("SELECT status FROM evento WHERE slug = ?", String.class, slug);
    }
}
