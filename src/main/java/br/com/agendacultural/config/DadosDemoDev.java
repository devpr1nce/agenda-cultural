package br.com.agendacultural.config;

import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Só no perfil dev: cria um admin e um organizador para testar as telas. */
@Component
@Profile("dev")
@Order(1)
@ConditionalOnProperty("app.dev.criar-usuarios-demo")
public class DadosDemoDev implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemoDev.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String senha;

    public DadosDemoDev(UsuarioRepository usuarios, PasswordEncoder encoder,
                        @Value("${app.dev.senha-demo}") String senha) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        criarSeNaoExistir("Admin", "admin@agenda.local", Papel.ADMIN);
        criarSeNaoExistir("Organizador Demo", "organizador@agenda.local", Papel.ORGANIZADOR);
    }

    private void criarSeNaoExistir(String nome, String email, Papel papel) {
        if (usuarios.existsByEmailIgnoreCase(email)) {
            return;
        }
        usuarios.save(new Usuario(nome, email, encoder.encode(senha), papel));
        log.info("Usuário de demonstração criado: {} ({})", email, papel);
    }
}
