package br.com.agendacultural.integracao;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.SolicitacaoForm;
import br.com.agendacultural.usuario.SolicitacaoService;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import br.com.agendacultural.usuario.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Pedido de organizador, decisão do admin e gestão de contas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class AdministracaoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;
    @Autowired UsuarioService usuarioService;
    @Autowired SolicitacaoService solicitacoes;
    @Autowired PlatformTransactionManager transacoes;

    UsuarioLogado admin;
    UsuarioLogado ana;

    @BeforeEach
    void preparar() {
        jdbc.update("DELETE FROM auditoria");
        jdbc.update("DELETE FROM solicitacao_organizador");
        jdbc.update("DELETE FROM usuario");
        admin = criar("Admin", "admin@teste.com", Papel.ADMIN);
        ana = criar("Ana Júlia", "ana@teste.com", Papel.USUARIO);
    }

    @Test
    void pedidoAprovadoLiberaAAreaDoOrganizador() throws Exception {
        mvc.perform(get("/organizador/eventos").with(user(ana))).andExpect(status().isForbidden());
        pedir().andExpect(status().isCreated());
        solicitacaoDaAna().andExpect(jsonPath("$.ultima.status").value("PENDENTE"));
        mvc.perform(get("/admin/solicitacoes").with(user(admin)))
                .andExpect(content().string(containsString("Bar da Ana"))).andExpect(content().string(containsString("@bardaana")));

        decidir("aprovar").andExpect(flash().attribute("sucesso", "Pedido aprovado."));

        // A sessão antiga cai, e no login seguinte a área já abre.
        mvc.perform(get("/conta/organizador").with(user(ana))).andExpect(redirectedUrl("/login?encerrada"));
        ana = UsuarioLogado.de(usuarios.findById(ana.id()).orElseThrow());
        mvc.perform(get("/organizador/eventos").with(user(ana))).andExpect(status().isOk());
        assertThat(jdbc.queryForMap("SELECT usuario_id, acao, entidade_id FROM auditoria"))
                .containsEntry("usuario_id", admin.id()).containsEntry("acao", "APROVAR_ORGANIZADOR")
                .containsEntry("entidade_id", idDoPedido());
    }

    @Test
    void pedidoRecusadoMostraOMotivoEPermiteOutro() throws Exception {
        pedir();
        mvc.perform(post("/admin/solicitacoes/" + idDoPedido() + "/rejeitar").with(user(admin)).with(csrf())
                .param("motivo", "Não achamos o perfil")).andExpect(flash().attribute("sucesso", "Pedido recusado."));

        solicitacaoDaAna().andExpect(jsonPath("$.ultima.status").value("REJEITADA"))
                .andExpect(jsonPath("$.ultima.motivoRejeicao").value("Não achamos o perfil"));
        pedir().andExpect(status().isCreated());
        assertThat(papelDaAna()).isEqualTo("USUARIO");
    }

    @Test
    void pedidoJaAnalisadoNaoMudaDeNovo() throws Exception {
        pedir();
        decidir("rejeitar");
        decidir("aprovar").andExpect(flash().attribute("erro", "Este pedido já foi analisado"));
        assertThat(papelDaAna()).isEqualTo("USUARIO");
    }

    @Test
    void doisEnviosAoMesmoTempoViramUmPedido() throws Exception {
        SolicitacaoForm form = new SolicitacaoForm();
        form.setEstabelecimento("Bar");
        form.setContato("@bar");
        Callable<Boolean> envio = () -> {
            try {
                solicitacoes.solicitar(form, ana);
                return true;
            } catch (RegraNegocioException e) {
                return false;
            }
        };
        try (var executor = Executors.newFixedThreadPool(8)) {
            int aceitos = 0;
            for (Future<Boolean> f : executor.invokeAll(List.of(envio, envio, envio, envio, envio, envio, envio, envio))) {
                aceitos += f.get() ? 1 : 0;
            }
            assertThat(aceitos).isOne();
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM solicitacao_organizador", Integer.class)).isOne();
    }

    @Test
    void pedidoSemContatoOuRepetidoERecusado() throws Exception {
        solicitacaoDaAna().andExpect(jsonPath("$.ultima").isEmpty());
        enviarPedido("{\"estabelecimento\":\"Bar\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("contato"))
                .andExpect(jsonPath("$.campos[0].mensagem").value("Informe um site, Instagram ou telefone"));
        pedir();
        pedir().andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Você já tem um pedido em análise"));
    }

    @Test
    void visitanteNaoPedeNemVePedido() throws Exception {
        mvc.perform(get("/api/v1/conta/solicitacao")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/conta/solicitacao").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(value = Papel.class, names = {"USUARIO", "ORGANIZADOR"})
    void soAdminAdministra(Papel papel) throws Exception {
        UsuarioLogado intruso = criar("Intruso", "intruso@teste.com", papel);
        pedir();
        mvc.perform(get("/admin/solicitacoes").with(user(intruso))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/usuarios").with(user(intruso))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/solicitacoes/" + idDoPedido() + "/aprovar").with(user(intruso)).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/usuarios/" + ana.id() + "/desativar").with(user(intruso)).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/usuarios")).andExpect(redirectedUrlPattern("**/login?continuar=%2Fadmin%2Fusuarios"));
        assertThat(papelDaAna()).isEqualTo("USUARIO");
    }

    @Test
    void adminDesativaEReativaContas() throws Exception {
        mvc.perform(post("/admin/usuarios/" + ana.id() + "/desativar").with(user(admin)).with(csrf()));
        assertThat(ativo(ana)).isFalse();
        mvc.perform(post("/admin/usuarios/" + ana.id() + "/reativar").with(user(admin)).with(csrf()));
        assertThat(ativo(ana)).isTrue();

        mvc.perform(post("/admin/usuarios/" + admin.id() + "/desativar").with(user(admin)).with(csrf()))
                .andExpect(flash().attribute("erro", "Uma conta de administrador não pode ser desativada"));
        assertThat(ativo(admin)).isTrue();
    }

    @Test
    void contaDesativadaNaoPodeSerAprovada() throws Exception {
        pedir();
        usuarioService.desativar(ana.id(), admin);
        decidir("aprovar").andExpect(flash().attribute("erro", "A conta de quem pediu está desativada"));
        assertThat(papelDaAna()).isEqualTo("USUARIO");
    }

    @Test
    void aprovarPedidoAntigoNaoRebaixaQuemVirouAdmin() throws Exception {
        pedir();
        jdbc.update("UPDATE usuario SET papel = 'ADMIN' WHERE id = ?", ana.id());
        decidir("aprovar");
        assertThat(papelDaAna()).isEqualTo("ADMIN");
    }

    /** Um admin desativa a conta enquanto outro aprova o pedido dela: a desativação não pode se perder. */
    @Test
    void aprovarDuranteADesativacaoNaoReativaAConta() throws Exception {
        pedir();
        long pedido = idDoPedido();
        try (var executor = Executors.newSingleThreadExecutor()) {
            Future<?> aprovacao = new TransactionTemplate(transacoes).execute(tx -> {
                usuarioService.desativar(ana.id(), admin);
                usuarios.flush();
                Future<?> outra = executor.submit(() -> solicitacoes.aprovar(pedido, admin));
                // Tempo para a aprovação ler a conta (ou esperar por ela) antes deste commit.
                assertThatThrownBy(() -> outra.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
                return outra;
            });
            assertThatThrownBy(aprovacao::get).hasMessageContaining("A conta de quem pediu está desativada");
        }
        assertThat(ativo(ana)).isFalse();
        assertThat(papelDaAna()).isEqualTo("USUARIO");
    }

    @Test
    void buscaContasPorNomeSemAcentoEPorEmail() throws Exception {
        criar("Bruno", "bruno@teste.com", Papel.USUARIO);
        for (String q : List.of("julia", "ANA@")) {
            mvc.perform(get("/admin/usuarios").param("q", q).with(user(admin)))
                    .andExpect(content().string(containsString("ana@teste.com")))
                    .andExpect(content().string(not(containsString("bruno@teste.com"))));
        }
        mvc.perform(get("/admin/usuarios").param("q", "%").param("pagina", "2147483647").with(user(admin)))
                .andExpect(content().string(containsString("Nenhuma conta encontrada")));
    }

    @Test
    void promoveOPrimeiroAdminESoOPrimeiro() {
        usuarioService.promoverPrimeiroAdmin("ana@teste.com");
        assertThat(papelDaAna()).isEqualTo("USUARIO"); // já existe um admin

        jdbc.update("DELETE FROM usuario WHERE papel = 'ADMIN'");
        usuarioService.promoverPrimeiroAdmin("ninguem@teste.com"); // só avisa no log
        usuarioService.promoverPrimeiroAdmin("ANA@teste.com");
        assertThat(papelDaAna()).isEqualTo("ADMIN");
    }

    private UsuarioLogado criar(String nome, String email, Papel papel) {
        return UsuarioLogado.de(usuarios.save(new Usuario(nome, email, "x", papel)));
    }

    private ResultActions pedir() throws Exception {
        return enviarPedido("{\"estabelecimento\":\"Bar da Ana\",\"contato\":\"@bardaana\"}");
    }

    private ResultActions enviarPedido(String json) throws Exception {
        return mvc.perform(post("/api/v1/conta/solicitacao").with(user(ana)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions solicitacaoDaAna() throws Exception {
        return mvc.perform(get("/api/v1/conta/solicitacao").with(user(ana))).andExpect(status().isOk());
    }

    private ResultActions decidir(String acao) throws Exception {
        return mvc.perform(post("/admin/solicitacoes/" + idDoPedido() + "/" + acao).with(user(admin)).with(csrf()));
    }

    private Long idDoPedido() {
        return jdbc.queryForObject("SELECT max(id) FROM solicitacao_organizador", Long.class);
    }

    private String papelDaAna() {
        return jdbc.queryForObject("SELECT papel FROM usuario WHERE id = ?", String.class, ana.id());
    }

    private boolean ativo(UsuarioLogado u) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT ativo FROM usuario WHERE id = ?", Boolean.class, u.id()));
    }
}
