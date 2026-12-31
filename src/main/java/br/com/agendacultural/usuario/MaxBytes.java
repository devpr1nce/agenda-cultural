package br.com.agendacultural.usuario;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Limita o tamanho do texto em bytes UTF-8. O @Size conta caracteres,
 * e um caractere pode ocupar de 1 a 4 bytes: "a" ocupa 1, "ã" ocupa 2.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MaxBytes.Validador.class)
@interface MaxBytes {

    int value();

    String message() default "Texto longo demais";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<MaxBytes, String> {

        private int limite;

        @Override
        public void initialize(MaxBytes anotacao) {
            limite = anotacao.value();
        }

        @Override
        public boolean isValid(String texto, ConstraintValidatorContext contexto) {
            return texto == null || texto.getBytes(StandardCharsets.UTF_8).length <= limite;
        }
    }
}
