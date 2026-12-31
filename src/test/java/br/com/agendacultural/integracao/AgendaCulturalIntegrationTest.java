package br.com.agendacultural.integracao;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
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
 * Sobe um PostgreSQL de verdade num container, roda as migrations do Flyway
 * e testa a aplicação inteira. Sem Docker na máquina, o teste é pulado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class AgendaCulturalIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;

    @Test
    void agendaEPublica() throws Exception {
        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("O que fazer em Maceió")));
    }

    @Test
    void documentacaoDaApiNaoExisteForaDoDesenvolvimento() throws Exception {
        for (String url : new String[] {"/v3/api-docs", "/swagger-ui.html", "/swagger-ui/index.html"}) {
            mvc.perform(get(url)).andExpect(status().isNotFound());
        }
    }

    @Test
    void areaDoOrganizadorExigeLogin() throws Exception {
        mvc.perform(get("/organizador/eventos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void usuarioComumNaoEntraNaAreaDoOrganizador() throws Exception {
        mvc.perform(get("/organizador/eventos").with(user(logado("comum@teste.com", Papel.USUARIO))))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizadorCadastraLocal() throws Exception {
        UsuarioLogado org = logado("org@teste.com", Papel.ORGANIZADOR);
        mvc.perform(post("/organizador/locais").with(user(org)).with(csrf())
                        .param("nome", "Bar do Teste")
                        .param("endereco", "Rua A, 10")
                        .param("bairroId", "1"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/locais/bar-do-teste")).andExpect(status().isOk());
    }

    @Test
    void formularioSemTokenCsrfERecusado() throws Exception {
        mvc.perform(post("/organizador/locais").with(user(logado("org2@teste.com", Papel.ORGANIZADOR)))
                        .param("nome", "Sem CSRF"))
                .andExpect(status().isForbidden());
    }

    private UsuarioLogado logado(String email, Papel papel) {
        Usuario u = usuarios.findByEmailIgnoreCase(email)
                .orElseGet(() -> usuarios.save(new Usuario("Teste", email, "hash", papel)));
        return UsuarioLogado.de(u);
    }
}
