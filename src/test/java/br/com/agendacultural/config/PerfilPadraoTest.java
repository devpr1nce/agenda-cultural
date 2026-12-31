package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

/**
 * O perfil dev cria um admin com senha conhecida. Se ele for o padrão,
 * basta esquecer uma variável no deploy para essa conta existir em produção.
 */
class PerfilPadraoTest {

    @Test
    void configuracaoPrincipalNaoAtivaPerfil() throws Exception {
        var fontes = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));

        assertThat(fontes).isNotEmpty().allSatisfy(fonte -> {
            assertThat(fonte.getProperty("spring.application.name")).isEqualTo("agenda-cultural");
            assertThat(fonte.getProperty("spring.profiles.default")).isNull();
            assertThat(fonte.getProperty("spring.profiles.active")).isNull();
            // Sem valor padrão: a senha do banco precisa vir do ambiente.
            assertThat(fonte.getProperty("spring.datasource.password")).hasToString("${DB_PASSWORD}");
        });
    }
}
