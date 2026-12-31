package br.com.agendacultural.integracao;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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
            entrar("errada", "10.0.0.1").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
        }
        entrar(SENHA, "10.0.0.1").andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        entrar(SENHA, "10.0.0.2").andExpect(status().isOk());
    }

    @Test
    void loginCertoRecomecaAContagem() throws Exception {
        for (int rodada = 0; rodada < 3; rodada++) {
            for (int i = 0; i < 4; i++) {
                entrar("errada", "10.0.0.3").andExpect(status().isUnauthorized());
            }
            entrar(SENHA, "10.0.0.3").andExpect(status().isOk());
        }
    }

    /** Quem fixou uma sessão ou leu o token antes do login não pode aproveitá-los depois. */
    @Test
    void entrarTrocaASessaoEOToken() throws Exception {
        MvcResult antes = mvc.perform(get("/api/v1/csrf")).andReturn();
        MockHttpSession sessao = (MockHttpSession) antes.getRequest().getSession();
        String idAntigo = sessao.getId();
        String tokenAntigo = JsonPath.read(antes.getResponse().getContentAsString(), "$.token");

        mvc.perform(post("/api/v1/sessao").session(sessao).header("X-CSRF-TOKEN", tokenAntigo)
                        .contentType(MediaType.APPLICATION_JSON).content(login(SENHA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.nome").value("Org"))
                .andExpect(content().string(not(containsString(EMAIL))));

        assertThat(sessao.getId()).isNotEqualTo(idAntigo);
        mvc.perform(get("/organizador/locais").session(sessao)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/sessao").session(sessao).header("X-CSRF-TOKEN", tokenAntigo))
                .andExpect(status().isForbidden());
    }

    @Test
    void contaDesativadaNaoEntraNemERevelada() throws Exception {
        jdbc.update("UPDATE usuario SET ativo = false");
        entrar(SENHA, "10.0.0.6").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void entrarExigeTokenCsrfEOsDoisCampos() throws Exception {
        mvc.perform(post("/api/v1/sessao").contentType(MediaType.APPLICATION_JSON).content(login(SENHA)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/sessao").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.length()").value(2));
    }

    /** O formulário antigo não pode sobrar como atalho para testar senhas sem limite. */
    @Test
    void aEntradaAntigaNaoExisteMais() throws Exception {
        MvcResult resposta = mvc.perform(post("/login").with(csrf()).param("email", EMAIL).param("password", SENHA))
                .andExpect(status().isMethodNotAllowed()).andReturn();
        mvc.perform(get("/organizador/locais").session((MockHttpSession) resposta.getRequest().getSession()))
                .andExpect(redirectedUrlPattern("**/login?continuar=%2Forganizador%2Flocais"));
    }

    @Test
    void cadastroEmMassaEBloqueado() throws Exception {
        for (int i = 0; i < 20; i++) {
            cadastrar(i).andExpect(status().isCreated());
        }
        cadastrar(20).andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "3600"));
        assertThat(jdbc.queryForList("SELECT DISTINCT papel FROM usuario WHERE nome = 'Novo'", String.class))
                .containsExactly("USUARIO");
    }

    @Test
    void doisCadastrosAoMesmoTempoViramUmaConta() throws Exception {
        Callable<Integer> envio = () -> cadastrar("10.0.0.7", 99).andReturn().getResponse().getStatus();
        List<Integer> respostas = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(4)) {
            for (Future<Integer> f : executor.invokeAll(List.of(envio, envio, envio, envio))) {
                respostas.add(f.get());
            }
        }
        assertThat(respostas).containsExactlyInAnyOrder(201, 409, 409, 409);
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
    }

    private ResultActions entrar(String senha, String ip) throws Exception {
        return mvc.perform(post("/api/v1/sessao").with(csrf()).with(r -> { r.setRemoteAddr(ip); return r; })
                .contentType(MediaType.APPLICATION_JSON).content(login(senha)));
    }

    private static String login(String senha) {
        return "{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(EMAIL, senha);
    }

    private ResultActions cadastrar(int i) throws Exception {
        return cadastrar("10.0.0.4", i);
    }

    private ResultActions cadastrar(String ip, int i) throws Exception {
        return mvc.perform(post("/api/v1/contas").with(csrf()).with(r -> { r.setRemoteAddr(ip); return r; })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Novo\",\"email\":\"novo%d@teste.com\",\"senha\":\"12345678\"}".formatted(i)));
    }
}
