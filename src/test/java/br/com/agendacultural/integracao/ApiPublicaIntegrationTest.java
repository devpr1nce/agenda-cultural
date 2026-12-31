package br.com.agendacultural.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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

/** API pública com os eventos de demonstração do perfil dev. Cada teste desfaz o que mudou no banco. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class ApiPublicaIntegrationTest {

    private static final String API = "/api/v1";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;
    @Autowired EntityManager entidades;

    /** A condição em SQL é escrita à parte, para conferir o resultado da consulta da aplicação. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            periodo=PROXIMOS               | true
            periodo=HOJE                   | dia <= hoje AND termina > hoje
            periodo=AMANHA                 | dia <= hoje + 1 AND termina > hoje + 1
            gratuito=true                  | e.gratuito
            precoMax=30                    | e.gratuito OR e.preco_minimo <= 30
            q=FORRO                        | e.titulo LIKE '%Forró%' OR l.nome LIKE '%Forró%'
            q=meia-lua                     | l.nome LIKE '%Meia-Lua%' OR e.titulo LIKE '%Meia-Lua%'
            categoriaId=1                  | e.categoria_id = 1
            categoriaId=1&gratuito=true    | e.categoria_id = 1 AND e.gratuito
            q=nadadisso                    | false""")
    void cadaFiltroDevolveOsEventosCertos(String filtros, String condicao) throws Exception {
        int esperado = jdbc.queryForObject("""
                SELECT count(*) FROM (SELECT ev.*, (ev.inicio AT TIME ZONE 'America/Sao_Paulo')::date AS dia,
                                             ev.fim AT TIME ZONE 'America/Sao_Paulo' AS termina,
                                             (now() AT TIME ZONE 'America/Sao_Paulo')::date AS hoje FROM evento ev) e
                JOIN local l ON l.id = e.local_id
                WHERE l.ativo AND e.status IN ('PUBLICADO', 'CANCELADO') AND e.fim > now() AND (%s)"""
                .formatted(condicao), Integer.class);
        mvc.perform(get(API + "/eventos?" + filtros)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(esperado))
                .andExpect(jsonPath("$.itens", hasSize(Math.min(esperado, 12))));
    }

    @Test
    void eventoTrazOsDadosDaPagina() throws Exception {
        String slug = slugDe("Forró no Quintal");
        mvc.perform(get(API + "/eventos/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Forró no Quintal"))
                .andExpect(jsonPath("$.inicio").value(endsWith("Z")))
                .andExpect(jsonPath("$.status").value("PUBLICADO"))
                .andExpect(jsonPath("$.precoMinimo").value(25.0))
                .andExpect(jsonPath("$.local.nome").value("Quintal da Sanfona"))
                .andExpect(jsonPath("$.local.bairro").value("Jatiúca"))
                .andExpect(jsonPath("$.categoria.nome").value("Música ao vivo"))
                .andExpect(jsonPath("$.classificacao").isNotEmpty())
                .andExpect(jsonPath("$.descricao").isNotEmpty());
    }

    @Test
    void rascunhoELocalDesativadoNaoAparecem() throws Exception {
        String rascunho = jdbc.queryForObject("SELECT slug FROM evento WHERE status = 'RASCUNHO' LIMIT 1", String.class);
        mvc.perform(get(API + "/eventos/" + rascunho)).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.detail").value("Evento não encontrado"));

        jdbc.update("UPDATE local SET ativo = false WHERE slug = 'bar-meia-lua'");
        mvc.perform(get(API + "/locais/bar-meia-lua")).andExpect(status().isNotFound());
        assertThat(corpo(API + "/locais")).doesNotContain("bar-meia-lua");
        assertThat(corpo(API + "/vitrine")).doesNotContain("bar-meia-lua");
    }

    @Test
    void vitrineRespeitaAsRegrasDosDestaques() throws Exception {
        String json = corpo(API + "/vitrine");
        List<Map<String, Object>> destaques = JsonPath.read(json, "$.destaques");
        assertThat(destaques).hasSizeBetween(3, 6).allSatisfy(d -> {
            assertThat(d.get("imagemCapaUrl")).isNotNull();
            assertThat(d.get("status")).isEqualTo("PUBLICADO");
        });
        assertThat(destaques.stream().collect(Collectors.groupingBy(d -> d.get("categoria"), Collectors.counting())).values())
                .allSatisfy(n -> assertThat(n).isLessThanOrEqualTo(2));

        List<Map<String, Object>> fileiras = JsonPath.read(json, "$.fileiras");
        assertThat(fileiras).extracting(f -> f.get("titulo")).contains("Entrada gratuita", "Música ao vivo");
        assertThat(fileiras).allSatisfy(f -> assertThat((List<?>) f.get("eventos")).hasSizeBetween(3, 12));
        assertThat(json).doesNotContain("CANCELADO");
    }

    @Test
    void vitrineMostraUmaDataPorSerieNosDestaques() throws Exception {
        // Todos os eventos passam a ser datas de uma mesma série.
        jdbc.update("""
                INSERT INTO serie_evento (frequencia, primeira_data, hora_inicio, duracao_minutos, data_limite, proxima_data,
                    status, titulo, local_id, categoria_id, gratuito, classificacao_etaria, criado_por)
                SELECT 'SEMANAL', current_date, '20:00', 60, current_date + 90, current_date, 'PUBLICADA', 'Série',
                    local_id, categoria_id, true, 'LIVRE', criado_por FROM evento LIMIT 1""");
        jdbc.update("""
                UPDATE evento e SET serie_id = (SELECT max(id) FROM serie_evento), data_prevista = DATE '2030-01-01' + n.dia
                FROM (SELECT id, row_number() OVER (ORDER BY id)::int AS dia FROM evento) n WHERE n.id = e.id""");
        mvc.perform(get(API + "/vitrine")).andExpect(jsonPath("$.destaques", hasSize(1)));
    }

    @Test
    void vitrineSemEventosContinuaRespondendo() throws Exception {
        jdbc.update("DELETE FROM evento");
        mvc.perform(get(API + "/vitrine")).andExpect(status().isOk())
                .andExpect(jsonPath("$.destaques", hasSize(0))).andExpect(jsonPath("$.fileiras", hasSize(0)));
    }

    @Test
    void locaisCategoriasBairrosESite() throws Exception {
        mvc.perform(get(API + "/locais")).andExpect(jsonPath("$", hasSize(7)));
        mvc.perform(get(API + "/locais/bar-meia-lua")).andExpect(jsonPath("$.endereco").value("Travessa do Mercado, 45"))
                .andExpect(jsonPath("$.eventos[*].titulo").value(hasItem("Jazz à Meia-Luz")));
        mvc.perform(get(API + "/categorias")).andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].nome").isNotEmpty());
        mvc.perform(get(API + "/bairros")).andExpect(jsonPath("$", hasSize(49)));
        mvc.perform(get(API + "/site")).andExpect(jsonPath("$.onde").value("em Maceió"))
                .andExpect(jsonPath("$.zona").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/vitrine", "/eventos", "/locais", "/locais/bar-meia-lua", "/categorias", "/bairros", "/site"})
    void naoVazaDadoPessoalNemCriaSessao(String rota) throws Exception {
        String json = mvc.perform(get(API + rota)).andExpect(status().isOk())
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"))
                .andReturn().getResponse().getContentAsString();
        assertThat(json.toLowerCase()).doesNotContain("agenda.local", "senha", "organizador", "criadopor", "email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"categoriaId=abc", "periodo=ONTEM", "precoMax=1.999", "precoMax=1e-999999999"})
    void filtroInvalidoDiz400ComOCampo(String filtro) throws Exception {
        mvc.perform(get(API + "/eventos?" + filtro)).andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.campos[0].campo").value(filtro.split("=")[0]))
                .andExpect(jsonPath("$.campos[0].mensagem").isNotEmpty())
                .andExpect(content().string(not(containsString("java."))));
    }

    @Test
    void rotaProtegidaDaApiResponde401EAsPaginasContinuamNoLogin() throws Exception {
        mvc.perform(get(API + "/organizador/eventos")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/organizador/eventos")).andExpect(redirectedUrlPattern("**/login?continuar=%2Forganizador%2F*"));
        mvc.perform(get("/organizador/eventos").accept("text/html")).andExpect(redirectedUrlPattern("**/login?continuar=%2Forganizador%2F*"));
    }

    @Test
    void faltaDePermissaoEhJsonSoNaApi() throws Exception {
        UsuarioLogado organizador = UsuarioLogado.de(usuarios.findByEmailIgnoreCase("organizador@agenda.local").orElseThrow());
        mvc.perform(post(API + "/eventos").with(user(organizador))).andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        // Sem corpo próprio, o Spring Boot mostra a página templates/error/403.html.
        mvc.perform(get("/admin/usuarios").with(user(organizador))).andExpect(status().isForbidden())
                .andExpect(content().string(""));
    }

    @Test
    void parametroDeTipoErradoNaoMostraDetalheInterno() throws Exception {
        mvc.perform(get(API + "/locais?bairroId=abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("bairroId"));
    }

    @Test
    void sessaoDeContaDesativadaRecebe401NaApi() throws Exception {
        UsuarioLogado logado = UsuarioLogado.de(usuarios.findByEmailIgnoreCase("organizador@agenda.local").orElseThrow());
        mvc.perform(get(API + "/eventos").with(user(logado))).andExpect(status().isOk());
        jdbc.update("UPDATE usuario SET ativo = false WHERE id = ?", logado.id());
        entidades.clear(); // a transação do teste guardaria a conta antiga
        mvc.perform(get(API + "/eventos").with(user(logado))).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(containsString("sessão")));
    }

    @Test
    void documentacaoListaAsRotas() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/vitrine']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/eventos/{slug}']").exists())
                .andExpect(jsonPath("$.paths['/eventos']").doesNotExist())
                // Dois records com o mesmo nome simples viram um só no OpenAPI, e os tipos do front-end sairiam errados.
                .andExpect(jsonPath("$.components.schemas.LocalDoEvento.properties.endereco").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.LocalComEndereco.properties.endereco").exists());
    }

    private String slugDe(String titulo) {
        return jdbc.queryForObject("SELECT slug FROM evento WHERE titulo = ? ORDER BY inicio LIMIT 1", String.class, titulo);
    }

    private String corpo(String url) throws Exception {
        return mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
