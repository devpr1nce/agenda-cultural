package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import br.com.agendacultural.catalogo.BairroIbge;
import br.com.agendacultural.catalogo.IbgeClient;
import br.com.agendacultural.config.EventosDemoDev;
import br.com.agendacultural.evento.EventoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Perfil dev com outra cidade em banco novo: os bairros precisam chegar antes dos eventos fictícios. */
@SpringBootTest(properties = {"app.cidade-ibge=2611606", "app.ibge.importar=2611606"})
@ActiveProfiles("dev")
@Testcontainers(disabledWithoutDocker = true)
class OutraCidadeDemoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    /** Já responde durante a inicialização, que é quando o importador roda. */
    @TestConfiguration
    static class IbgeFalso {
        @Bean
        @Primary
        IbgeClient ibgeFalso() {
            IbgeClient ibge = mock(IbgeClient.class);
            when(ibge.buscarBairros(2611606)).thenReturn(List.of(new BairroIbge(2611606001L, "Recife", "Recife", "PE")));
            return ibge;
        }
    }

    @Autowired EventosDemoDev demo;
    @Autowired EventoRepository eventos;
    @Autowired JdbcTemplate jdbc;

    @Test
    void importaOsBairrosAntesDosEventosDemoESemBairrosNaoFalha() {
        assertThat(eventos.count()).isPositive();
        assertThat(jdbc.queryForList("SELECT DISTINCT b.nome FROM local l JOIN bairro b ON b.id = l.bairro_id", String.class))
                .containsExactly("Recife");

        // IBGE fora do ar no primeiro início: a cidade fica sem nenhum bairro.
        jdbc.update("DELETE FROM evento");
        jdbc.update("DELETE FROM serie_evento");
        jdbc.update("DELETE FROM local");
        jdbc.update("DELETE FROM bairro WHERE codigo_ibge = 2611606001");

        demo.run(null);
        assertThat(eventos.count()).isZero();
    }
}
