package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Login de verdade, com sessão: limite de tentativas e conta que muda depois do login. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class ContasIntegrationTest {

    private static final String SENHA = "senha-certa";
    private static final String EMAIL = "org@teste.com";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void criarConta() {
        jdbc.update("DELETE FROM usuario");
        usuarios.save(new Usuario("Org", EMAIL, encoder.encode(SENHA), Papel.ORGANIZADOR));
    }

    @Test
    void depoisDeCincoErrosNemASenhaCertaEntra() throws Exception {
        for (int i = 0; i < 5; i++) {
            entrar("errada", "10.0.0.1").andExpect(redirectedUrl("/login?error"));
        }
        entrar(SENHA, "10.0.0.1").andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        entrar(SENHA, "10.0.0.2").andExpect(redirectedUrl("/eventos"));
    }

    @Test
    void loginCertoRecomecaAContagem() throws Exception {
        for (int rodada = 0; rodada < 3; rodada++) {
            for (int i = 0; i < 4; i++) {
                entrar("errada", "10.0.0.3").andExpect(redirectedUrl("/login?error"));
            }
            entrar(SENHA, "10.0.0.3").andExpect(redirectedUrl("/eventos"));
        }
    }

    @Test
    void cadastroEmMassaEBloqueadoMasATelaContinuaAbrindo() throws Exception {
        for (int i = 0; i < 20; i++) {
            cadastrar(i).andExpect(redirectedUrl("/login"));
        }
        cadastrar(20).andExpect(status().isTooManyRequests());
        mvc.perform(get("/registro").with(r -> { r.setRemoteAddr("10.0.0.4"); return r; })).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE usuario SET ativo = false",
            "UPDATE usuario SET papel = 'USUARIO'",
            "UPDATE usuario SET senha_hash = 'outra'",
            "DELETE FROM usuario"
    })
    void mudancaNaContaEncerraASessaoAberta(String mudanca) throws Exception {
        MockHttpSession sessao = (MockHttpSession) entrar(SENHA, "10.0.0.5").andReturn().getRequest().getSession();
        mvc.perform(get("/organizador/locais").session(sessao)).andExpect(status().isOk());

        jdbc.update(mudanca);

        mvc.perform(get("/organizador/locais").session(sessao)).andExpect(redirectedUrl("/login?encerrada"));
        assertThat(sessao.isInvalid()).isTrue();
        mvc.perform(get("/login").param("encerrada", ""))
                .andExpect(content().string(containsString("Sua sessão foi encerrada")));
    }

    private ResultActions entrar(String senha, String ip) throws Exception {
        return mvc.perform(post("/login").with(csrf()).with(r -> { r.setRemoteAddr(ip); return r; })
                .param("email", EMAIL).param("password", senha));
    }

    private ResultActions cadastrar(int i) throws Exception {
        return mvc.perform(post("/registro").with(csrf()).with(r -> { r.setRemoteAddr("10.0.0.4"); return r; })
                .param("nome", "Novo").param("email", "novo" + i + "@teste.com").param("senha", "12345678"));
    }
}
