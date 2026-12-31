package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * O front-end gera os tipos dele a partir de frontend/openapi.json. Se a API mudar e o arquivo não, este teste falha.
 * Para atualizar: ./mvnw test -Dtest=ContratoApiIntegrationTest -Dcontrato.atualizar=true
 * e depois, em frontend/: npm run tipos
 */
@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.writer-with-order-by-keys=true"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class ContratoApiIntegrationTest {

    private static final Path ARQUIVO = Path.of("frontend/openapi.json");

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;

    @Test
    void contratoDoFrontEndEstaEmDia() throws Exception {
        ObjectMapper json = new ObjectMapper();
        var atual = json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        if (Boolean.getBoolean("contrato.atualizar")) {
            String texto = json.writer(SerializationFeature.INDENT_OUTPUT).writeValueAsString(atual);
            Files.writeString(ARQUIVO, texto.replace("\r\n", "\n") + "\n");
        }
        assertThat(json.readTree(Files.readString(ARQUIVO))).isEqualTo(atual);
    }
}
