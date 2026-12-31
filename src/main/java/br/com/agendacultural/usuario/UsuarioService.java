package br.com.agendacultural.usuario;

import br.com.agendacultural.auditoria.Auditoria;
import br.com.agendacultural.auditoria.AuditoriaRepository;
import br.com.agendacultural.shared.BuscaTexto;
import br.com.agendacultural.shared.RecursoNaoEncontradoException;
import br.com.agendacultural.shared.RegraNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);
    private static final String EMAIL_EM_USO = "Já existe uma conta com este e-mail";
    private static final int CONTAS_POR_PAGINA = 30;
    private static final int PAGINA_MAXIMA = 10_000;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final AuditoriaRepository auditoria;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder, AuditoriaRepository auditoria) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.auditoria = auditoria;
    }

    /** Todo cadastro novo nasce como USUARIO. Virar organizador exige aprovação. */
    @Transactional
    public Usuario registrar(RegistroForm form) {
        if (usuarios.existsByEmailIgnoreCase(form.getEmail())) {
            throw new RegraNegocioException(EMAIL_EM_USO);
        }
        String hash = encoder.encode(form.getSenha());
        try {
            return usuarios.saveAndFlush(new Usuario(form.getNome().trim(), form.getEmail().trim(), hash, Papel.USUARIO));
        } catch (DataIntegrityViolationException e) {
            // Dois envios ao mesmo tempo passam pela conferência acima; o índice único barra o segundo.
            throw new RegraNegocioException(EMAIL_EM_USO);
        }
    }

    // ---------- administração ----------

    @Transactional(readOnly = true)
    public Page<Usuario> buscar(String texto, int pagina) {
        String q = texto.trim();
        var ordem = PageRequest.of(Math.clamp(pagina, 0, PAGINA_MAXIMA), CONTAS_POR_PAGINA, Sort.by("nome", "id"));
        return usuarios.findAll((root, query, cb) -> q.isEmpty() ? cb.conjunction() : cb.or(
                BuscaTexto.contem(cb, root.get("nome"), q),
                BuscaTexto.contem(cb, root.get("email"), q)), ordem);
    }

    /** O ContaAtualizadaFilter encerra as sessões abertas. Locais e eventos da conta continuam no ar. */
    @Transactional
    public void desativar(Long id, UsuarioLogado admin) {
        buscarParaAlterar(id).desativar();
        auditoria.save(new Auditoria(admin.id(), "DESATIVAR_CONTA", "USUARIO", id));
    }

    @Transactional
    public void reativar(Long id, UsuarioLogado admin) {
        buscarParaAlterar(id).reativar();
        auditoria.save(new Auditoria(admin.id(), "REATIVAR_CONTA", "USUARIO", id));
    }

    /**
     * Só vale enquanto não existir nenhum admin: esquecer a variável no servidor não cria outro depois.
     * A conta precisa já existir, então não há senha padrão em lugar nenhum.
     */
    @Transactional
    public void promoverPrimeiroAdmin(String email) {
        if (usuarios.existsByPapel(Papel.ADMIN)) {
            return;
        }
        usuarios.findParaAlterarByEmailIgnoreCase(email).ifPresentOrElse(usuario -> {
            usuario.virarAdmin();
            auditoria.save(new Auditoria(null, "PROMOVER_PRIMEIRO_ADMIN", "USUARIO", usuario.getId()));
            log.info("Conta {} promovida a administrador", usuario.getId());
        }, () -> log.warn("ADMIN_EMAIL não corresponde a nenhuma conta. Cadastre-se no site e reinicie a aplicação"));
    }

    private Usuario buscarParaAlterar(Long id) {
        return usuarios.findParaAlterarById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }
}
