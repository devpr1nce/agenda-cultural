package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

/** Fora do perfil dev, a aplicação não sobe com a senha que está pública no repositório. */
class ConexaoObrigatoriaTest {

    private final MockEnvironment ambiente = new MockEnvironment()
            .withProperty("spring.datasource.url", "${DB_URL}")
            .withProperty("spring.datasource.username", "${DB_USER}")
            .withProperty("spring.datasource.password", "${DB_PASSWORD}");

    @Test
    void semVariaveisDizQuaisFaltam() {
        assertThatThrownBy(this::verificar).hasMessageContainingAll("DB_URL", "DB_USER", "DB_PASSWORD");
    }

    @Test
    void variavelVaziaContaComoFaltando() {
        definir("");
        assertThatThrownBy(this::verificar).hasMessageContaining("DB_PASSWORD").hasMessageNotContaining("DB_URL");
    }

    @Test
    void recusaASenhaPublicaDoRepositorio() {
        definir("agenda");
        assertThatThrownBy(this::verificar).hasMessageContaining("DB_PASSWORD");
    }

    @Test
    void aceitaConexaoCompleta() {
        definir("uma-senha-so-minha");
        assertThatCode(this::verificar).doesNotThrowAnyException();
    }

    @Test
    void perfilDevAceitaASenhaPadrao() {
        definir("agenda");
        ambiente.setActiveProfiles("dev");
        assertThatCode(this::verificar).doesNotThrowAnyException();
    }

    private void definir(String senha) {
        ambiente.withProperty("DB_URL", "jdbc:postgresql://db/agenda").withProperty("DB_USER", "agenda")
                .withProperty("DB_PASSWORD", senha);
    }

    private void verificar() {
        new ConexaoObrigatoria().postProcessEnvironment(ambiente, new SpringApplication());
    }
}
