package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.util.List;

import br.com.agendacultural.catalogo.Bairro;
import br.com.agendacultural.catalogo.BairroIbge;
import br.com.agendacultural.catalogo.BairroRepository;
import br.com.agendacultural.catalogo.BairroService;
import org.flywaydb.core.Flyway;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Lista de Maceió, migração de um banco já em uso e importação de outras cidades. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class BairrosIntegrationTest {

    private static final int IPOJUCA = 2607208;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired BairroService service;
    @Autowired BairroRepository bairros;
    @Autowired JdbcTemplate jdbc;

    @Test
    void maceioTemOs49BairrosDoCenso() {
        assertThat(service.daCidadeAtual()).hasSize(49)
                .allSatisfy(b -> assertThat(b.getCodigoIbge()).isBetween(2704302001L, 2704302050L))
                .extracting(Bairro::getNome)
                .doesNotHaveDuplicates()
                .contains("Jacintinho", "Trapiche da Barra", "Vergel do Lago", "Riacho Doce");
    }

    /** Refaz o caminho de quem já usa o sistema: para na V8, cadastra um local e só então aplica a V9. */
    @Test
    void migracaoMantemOBairroDosLocaisJaCadastrados() {
        jdbc.execute("CREATE SCHEMA antigo");
        var config = Flyway.configure().schemas("antigo")
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        config.target("8").load().migrate();
        jdbc.update("INSERT INTO antigo.usuario (nome, email, senha_hash) VALUES ('Org', 'o@teste.com', 'x')");
        jdbc.update("""
                INSERT INTO antigo.local (organizador_id, bairro_id, nome, slug, endereco)
                SELECT u.id, b.id, 'Bar', 'bar', 'Rua A' FROM antigo.usuario u, antigo.bairro b WHERE b.nome = 'Poço'""");

        config.target("9").load().migrate();

        assertThat(jdbc.queryForObject("""
                SELECT b.codigo_ibge FROM antigo.local l JOIN antigo.bairro b ON b.id = l.bairro_id""", Long.class))
                .isEqualTo(2704302034L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM antigo.bairro", Integer.class)).isEqualTo(49);
    }

    @Test
    @Transactional
    void importarDeNovoNaoDuplicaEAtualizaONome() {
        // Ipojuca tem mesmo dois bairros chamados Centro no IBGE.
        assertThat(service.sincronizar(IPOJUCA, List.of(ipojuca(1, "Centro"), ipojuca(2, "Centro")))).isEqualTo(2);
        assertThat(service.sincronizar(IPOJUCA, List.of(ipojuca(1, "Centro"), ipojuca(2, "Centro Novo")))).isZero();

        assertThat(bairros.findByCidadeCodigoIbgeOrderByNomeAsc(IPOJUCA))
                .extracting(Bairro::getNome).containsExactly("Centro", "Centro Novo");
    }

    @Test
    @Transactional
    void aproveitaBairroCadastradoAMao() {
        jdbc.update("""
                INSERT INTO bairro (cidade_id, nome) SELECT id, 'Bairro Manual' FROM cidade WHERE codigo_ibge = 2704302""");

        int criados = service.sincronizar(2704302, List.of(new BairroIbge(2704302099L, "Bairro Manual", "Maceió", "AL")));

        assertThat(criados).isZero();
        assertThat(service.daCidadeAtual()).hasSize(50); // nada foi apagado nem duplicado
    }

    @Test
    @Transactional
    void telasNaoMisturamBairrosDeOutraCidade() throws Exception {
        service.sincronizar(IPOJUCA, List.of(ipojuca(3, "Porto de Galinhas")));

        for (String tela : List.of("/api/v1/bairros", "/locais")) {
            mvc.perform(get(tela))
                    .andExpect(content().string(Matchers.containsString("Jacintinho")))
                    .andExpect(content().string(Matchers.not(Matchers.containsString("Porto de Galinhas"))));
        }
    }

    private static BairroIbge ipojuca(int n, String nome) {
        return new BairroIbge(2607208000L + n, nome, "Ipojuca", "PE");
    }
}
