package br.com.agendacultural.usuario;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Ao iniciar, promove a conta de app.admin-email, se ainda não existir nenhum admin. */
@Component
@Order(3) // depois do DadosDemoDev, que já cria um admin em desenvolvimento
public class PrimeiroAdmin implements ApplicationRunner {

    private final UsuarioService usuarios;
    private final String email;

    public PrimeiroAdmin(UsuarioService usuarios, @Value("${app.admin-email}") String email) {
        this.usuarios = usuarios;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!email.isBlank()) {
            usuarios.promoverPrimeiroAdmin(email.trim());
        }
    }
}
