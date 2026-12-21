package br.com.agendacultural.usuario;

import br.com.agendacultural.shared.RegraNegocioException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    /** Todo cadastro novo nasce como USUARIO. Virar organizador exige aprovação. */
    @Transactional
    public Usuario registrar(RegistroForm form) {
        if (usuarios.existsByEmailIgnoreCase(form.getEmail())) {
            throw new RegraNegocioException("Já existe uma conta com este e-mail");
        }
        String hash = encoder.encode(form.getSenha());
        return usuarios.save(new Usuario(form.getNome().trim(), form.getEmail().trim(), hash, Papel.USUARIO));
    }
}
