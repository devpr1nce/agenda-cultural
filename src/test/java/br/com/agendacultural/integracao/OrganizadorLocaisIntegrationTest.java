package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** API dos locais do organizador: o caminho inteiro e quem pode mexer em quê. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class OrganizadorLocaisIntegrationTest {

    private static final String LOCAIS = "/api/v1/organizador/locais";
    private static final String BAR = """
            {"nome":"%s","descricao":"Palco pequeno","endereco":"Rua A, 10","bairroId":1,"latitude":-9.665833123456789,
             "longitude":null,"telefone":"","instagram":"@bar","site":""}""";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;

    UsuarioLogado dono;
    UsuarioLogado outro;
    UsuarioLogado admin;

    @BeforeEach
    void preparar() {
        jdbc.update("DELETE FROM local");
        jdbc.update("DELETE FROM usuario");
        dono = criar("dono@teste.com", Papel.ORGANIZADOR);
        outro = criar("outro@teste.com", Papel.ORGANIZADOR);
        admin = criar("admin@teste.com", Papel.ADMIN);
    }

    @Test
    void criaEditaDesativaEReativa() throws Exception {
        enviar(post(LOCAIS), dono, BAR.formatted("Bar do Teste"), 201);
        long id = idDoLocal();
        mvc.perform(get(LOCAIS).with(user(dono))).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Bar do Teste")).andExpect(jsonPath("$[0].ativo").value(true));
        mvc.perform(get(LOCAIS + "/" + id).with(user(dono))).andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").value(-9.665833)).andExpect(jsonPath("$.longitude").isEmpty())
                .andExpect(jsonPath("$.bairroId").value(1));

        // Mudar o nome não muda o endereço da página, que já pode ter sido compartilhado.
        enviar(put(LOCAIS + "/" + id), dono, BAR.formatted("Bar Novo"), 204);
        mvc.perform(get("/api/v1/locais/bar-do-teste")).andExpect(jsonPath("$.nome").value("Bar Novo"));

        // Repetir o pedido não inverte a situação, como acontecia com um botão de alternar.
        for (int i = 0; i < 2; i++) {
            enviar(post(LOCAIS + "/" + id + "/desativar"), dono, "", 204);
            mvc.perform(get("/api/v1/locais/bar-do-teste")).andExpect(status().isNotFound());
        }
        enviar(post(LOCAIS + "/" + id + "/ativar"), dono, "", 204);
        mvc.perform(get("/api/v1/locais/bar-do-teste")).andExpect(status().isOk());
    }

    @Test
    void outroOrganizadorNaoVeNemMexeMasOAdminSim() throws Exception {
        enviar(post(LOCAIS), dono, BAR.formatted("Bar"), 201);
        String local = LOCAIS + "/" + idDoLocal();

        mvc.perform(get(LOCAIS).with(user(outro))).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(local).with(user(outro))).andExpect(status().isForbidden());
        enviar(put(local), outro, BAR.formatted("Invadido"), 403);
        enviar(post(local + "/desativar"), outro, "", 403);
        assertThat(jdbc.queryForMap("SELECT nome, ativo FROM local")).containsEntry("nome", "Bar").containsEntry("ativo", true);

        mvc.perform(get(LOCAIS).with(user(admin))).andExpect(jsonPath("$[0].nome").value("Bar"));
        enviar(put(local), admin, BAR.formatted("Corrigido"), 204);
    }

    @Test
    void soOrganizadorEntraESempreComToken() throws Exception {
        UsuarioLogado comum = criar("comum@teste.com", Papel.USUARIO);
        mvc.perform(get(LOCAIS)).andExpect(status().isUnauthorized());
        mvc.perform(get(LOCAIS).with(user(comum))).andExpect(status().isForbidden());
        enviar(post(LOCAIS), comum, BAR.formatted("Bar"), 403);
        mvc.perform(post(LOCAIS).with(user(dono)).contentType(MediaType.APPLICATION_JSON).content(BAR.formatted("Bar")))
                .andExpect(status().isForbidden());
        for (String pagina : List.of("", "/novo", "/1/editar")) {
            mvc.perform(get("/organizador/locais" + pagina).with(user(dono))).andExpect(status().isOk());
            mvc.perform(get("/organizador/locais" + pagina).with(user(comum))).andExpect(status().isForbidden());
        }
    }

    @Test
    void dadosInvalidosELocalInexistente() throws Exception {
        mvc.perform(post(LOCAIS).with(user(dono)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome":" ","endereco":"Rua A","bairroId":null,"site":"javascript:alert(1)","latitude":91}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[?(@.campo=='nome')].mensagem").value("Informe o nome do local"))
                .andExpect(jsonPath("$.campos[?(@.campo=='bairroId')].mensagem").value("Escolha o bairro"))
                .andExpect(jsonPath("$.campos[?(@.campo=='site')]").exists())
                .andExpect(jsonPath("$.campos[?(@.campo=='latitude')].mensagem").value("A latitude vai de -90 a 90"));
        mvc.perform(get(LOCAIS + "/999999").with(user(dono))).andExpect(status().isNotFound());
    }

    private void enviar(MockHttpServletRequestBuilder pedido, UsuarioLogado quem, String json, int esperado) throws Exception {
        mvc.perform(pedido.with(user(quem)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(esperado));
    }

    private long idDoLocal() {
        return jdbc.queryForObject("SELECT max(id) FROM local", Long.class);
    }

    private UsuarioLogado criar(String email, Papel papel) {
        return UsuarioLogado.de(usuarios.save(new Usuario("Teste", email, "x", papel)));
    }
}
