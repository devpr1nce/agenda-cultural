package br.com.agendacultural.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** O BCrypt só aceita 72 bytes, e em UTF-8 uma letra com acento ocupa 2. */
class RegistroFormTest {

    private static ValidatorFactory fabrica;
    private static Validator validator;

    @BeforeAll
    static void criarValidator() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validator = fabrica.getValidator();
    }

    @AfterAll
    static void fecharFabrica() {
        fabrica.close();
    }

    @Test
    void aceitaSenhaComExatamente72Bytes() {
        assertThat(senhaValida("a".repeat(72))).isTrue();
        assertThat(senhaValida("ã".repeat(36))).isTrue();
    }

    @Test
    void recusaSenhaCurtaEmCaracteresMasLongaEmBytes() {
        // 37 caracteres, 74 bytes: passaria em um limite de 72 caracteres.
        assertThat(senhaValida("ã".repeat(37))).isFalse();
    }

    private boolean senhaValida(String senha) {
        RegistroForm form = new RegistroForm();
        form.setSenha(senha);
        return validator.validateProperty(form, "senha").isEmpty();
    }
}
