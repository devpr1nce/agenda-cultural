package br.com.agendacultural.integracao;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Entradas que a tela nunca enviaria, mas que qualquer pessoa pode mandar direto na URL.
 * Sobe em uma porta real porque o MockMvc não passa pelas páginas de erro.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;
    @Autowired TestRestTemplate http;
    @LocalServerPort int porta;

    UsuarioLogado dono;
    long localId;

    @BeforeEach
    void preparar() {
        jdbc.update("DELETE FROM evento");
        jdbc.update("DELETE FROM local");
        jdbc.update("DELETE FROM usuario");
        dono = UsuarioLogado.de(usuarios.save(new Usuario("Dono", "dono@teste.com", "x", Papel.ORGANIZADOR)));
        jdbc.update("""
                INSERT INTO local (organizador_id, bairro_id, nome, slug, endereco)
                VALUES (?, (SELECT min(id) FROM bairro), 'Bar', 'bar', 'Rua A')""", dono.id());
        localId = jdbc.queryForObject("SELECT id FROM local", Long.class);
    }

    @Test
    void cadastroComSenhaLongaEmBytesOuCaractereNuloERecusado() throws Exception {
        cadastrar("Ana", "ã".repeat(40)).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Senha longa demais")));
        cadastrar("Ana\\u0000", "12345678").andExpect(status().isBadRequest());
        assertThat(usuarios.existsByEmailIgnoreCase("ana@teste.com")).isFalse();
    }

    @Test
    void desativarOLocalTiraOEventoDoArAteReativar() throws Exception {
        jdbc.update("""
                INSERT INTO evento (local_id, categoria_id, titulo, slug, inicio, fim, gratuito, status, criado_por)
                VALUES (?, (SELECT min(id) FROM categoria), 'Show', 'show', now() + interval '1 day',
                        now() + interval '2 days', true, 'PUBLICADO', ?)""", localId, dono.id());
        mvc.perform(get("/eventos/show")).andExpect(status().isOk());

        alternarLocal();
        mvc.perform(get("/eventos/show")).andExpect(status().isNotFound());

        alternarLocal();
        mvc.perform(get("/eventos/show")).andExpect(status().isOk());
    }

    @Test
    void precoQueNaoCabeNoBancoVoltaAoFormulario() throws Exception {
        mvc.perform(post("/organizador/eventos").with(user(dono)).with(csrf())
                        .param("localId", String.valueOf(localId)).param("categoriaId", "1").param("titulo", "Show")
                        .param("inicio", "2099-01-01T20:00").param("fim", "2099-01-01T22:00")
                        .param("precoMinimo", "100000000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Use um preço de até 99.999.999,99")));
    }

    @Test
    void paginaAbsurdaNaoQuebraAAgenda() {
        assertThat(http.getForEntity("/api/v1/eventos?pagina=2147483647", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void enderecoRecusadoRecebePagina400() {
        ResponseEntity<String> resposta = abrir("/eventos;x=1");

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).contains("Não entendemos este pedido");
    }

    /** O PostgreSQL não aceita o caractere nulo em textos: sem a recusa, a busca daria erro 500. */
    @Test
    void caractereNuloNaBuscaRecebe400() {
        ResponseEntity<String> resposta = http.getForEntity(URI.create("/api/v1/eventos?q=a%00b"), String.class);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    /** Atrás do proxy, a aplicação recebe HTTP puro e só sabe do HTTPS pelo cabeçalho X-Forwarded-Proto. */
    @Test
    void atrasDoProxyHttpsProtegeCookieEPagina() {
        HttpHeaders resposta = http.exchange(RequestEntity.get(URI.create("http://localhost:" + porta + "/api/v1/csrf"))
                .header("X-Forwarded-Proto", "https").build(), String.class).getHeaders();

        assertThat(resposta.getFirst(HttpHeaders.SET_COOKIE)).contains("JSESSIONID", "Secure", "HttpOnly", "SameSite=Lax");
        assertThat(resposta.getFirst("Strict-Transport-Security")).contains("max-age=").doesNotContain("includeSubDomains");
        assertThat(resposta.getFirst("Content-Security-Policy"))
                .contains("default-src 'self'", "frame-ancestors 'none'").doesNotContain("unsafe-inline");
    }

    @ParameterizedTest
    @ValueSource(strings = {"latitude", "longitude"})
    void coordenadaAbsurdaVoltaAoFormulario(String campo) throws Exception {
        mvc.perform(post("/organizador/locais").with(user(dono)).with(csrf())
                        .param("nome", "Novo").param("endereco", "Rua B").param("bairroId", "1")
                        .param(campo, "1e-999999999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Coordenada inválida")));
    }

    /** Coordenada copiada do mapa costuma vir com mais casas do que o banco guarda. */
    @Test
    void coordenadaComMuitasCasasEAceita() throws Exception {
        mvc.perform(post("/organizador/locais").with(user(dono)).with(csrf())
                        .param("nome", "Novo").param("endereco", "Rua B").param("bairroId", "1")
                        .param("latitude", "-9.665833123456789"))
                .andExpect(status().is3xxRedirection());
    }

    private ResultActions cadastrar(String nome, String senha) throws Exception {
        return mvc.perform(post("/api/v1/contas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"%s\",\"email\":\"ana@teste.com\",\"senha\":\"%s\"}".formatted(nome, senha)));
    }

    private void alternarLocal() throws Exception {
        mvc.perform(post("/organizador/locais/" + localId + "/ativo").with(user(dono)).with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    /** URI pronta: o RestTemplate codificaria de novo o % de uma String. */
    private ResponseEntity<String> abrir(String caminho) {
        return http.exchange(RequestEntity.get(URI.create("http://localhost:" + porta + caminho))
                .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE).build(), String.class);
    }
}
