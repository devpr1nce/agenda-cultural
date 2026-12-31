package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** A entrega do front-end e o que o menu dele precisa. O index.html e o arquivo em assets são de teste. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class PaginaInicialIntegrationTest {

    private static final String SESSAO = "/api/v1/sessao";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;

    @Test
    void paginaNaoFicaGuardadaEOsArquivosFicamPorUmAno() throws Exception {
        // Guardar a página faria o navegador pedir arquivos de uma versão que já não existe.
        mvc.perform(get("/eventos?periodo=HOJE").accept("text/html")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(containsString("id=\"raiz\"")))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        mvc.perform(get("/assets/teste.js")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("immutable")));
        mvc.perform(get("/assets/nao-existe.js")).andExpect(status().isNotFound());
    }

    @Test
    void visitanteNaoTemUsuarioNemGanhaSessao() throws Exception {
        mvc.perform(get(SESSAO)).andExpect(status().isOk()).andExpect(content().json("{\"usuario\":null}"))
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(r -> assertThat(r.getRequest().getSession(false)).isNull());
    }

    @Test
    void sessaoDizSoNomeEPapel() throws Exception {
        mvc.perform(get(SESSAO).with(user(ana()))).andExpect(status().isOk())
                .andExpect(content().json("{\"usuario\":{\"nome\":\"Ana\",\"papel\":\"ORGANIZADOR\"}}"))
                .andExpect(content().string(not(containsString("ana@teste.com"))));
    }

    @Test
    void sairExigeOTokenEEncerraASessao() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        mvc.perform(delete(SESSAO).session(sessao).with(user(ana()))).andExpect(status().isForbidden());

        String csrf = mvc.perform(get("/api/v1/csrf").session(sessao).with(user(ana()))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(delete(SESSAO).session(sessao)
                        .header(JsonPath.read(csrf, "$.cabecalho"), JsonPath.<String>read(csrf, "$.token")))
                .andExpect(status().isNoContent());
        assertThat(sessao.isInvalid()).isTrue();
    }

    @Test
    void sairSemEstarLogadoNaoEhErro() throws Exception {
        mvc.perform(delete(SESSAO).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(SESSAO)).andExpect(jsonPath("$.usuario").isEmpty());
    }

    private UsuarioLogado ana() {
        return UsuarioLogado.de(usuarios.findByEmailIgnoreCase("ana@teste.com")
                .orElseGet(() -> usuarios.save(new Usuario("Ana", "ana@teste.com", "x", Papel.ORGANIZADOR))));
    }
}
