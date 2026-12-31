package br.com.agendacultural.local;

import java.util.List;

import br.com.agendacultural.catalogo.Bairro;
import br.com.agendacultural.catalogo.BairroRepository;
import br.com.agendacultural.shared.RecursoNaoEncontradoException;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.shared.SlugUtil;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LocalService {

    private final LocalRepository locais;
    private final BairroRepository bairros;
    private final UsuarioRepository usuarios;

    public LocalService(LocalRepository locais, BairroRepository bairros, UsuarioRepository usuarios) {
        this.locais = locais;
        this.bairros = bairros;
        this.usuarios = usuarios;
    }

    // ---------- área pública ----------

    public List<Local> listarAtivos(Long bairroId) {
        return bairroId == null
                ? locais.findByAtivoTrueOrderByNomeAsc()
                : locais.findByAtivoTrueAndBairroIdOrderByNomeAsc(bairroId);
    }

    public Local buscarPublicoPorSlug(String slug) {
        return locais.findBySlugAndAtivoTrue(slug)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Local não encontrado"));
    }

    // ---------- área do organizador ----------

    /** Admin vê todos os locais; organizador vê só os seus. */
    public List<Local> listarDoUsuario(UsuarioLogado usuario) {
        return usuario.isAdmin()
                ? locais.findAllByOrderByNomeAsc()
                : locais.findByOrganizadorIdOrderByNomeAsc(usuario.id());
    }

    /**
     * Autenticação diz QUEM é o usuário; autorização diz O QUE ele pode fazer.
     * Estar logado como organizador não basta: o local precisa ser dele.
     */
    public Local buscarParaEdicao(Long id, UsuarioLogado usuario) {
        Local local = locais.findWithBairroById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Local não encontrado"));
        if (!local.podeSerEditadoPor(usuario)) {
            throw new AccessDeniedException("Este local pertence a outro organizador");
        }
        return local;
    }

    @Transactional
    public Local criar(LocalForm form, UsuarioLogado usuario) {
        String slug = SlugUtil.unico(SlugUtil.gerar(form.getNome()), locais::existsBySlug);
        Local local = new Local(usuarios.getReferenceById(usuario.id()), slug);
        local.atualizar(form, buscarBairro(form.getBairroId()));
        return locais.save(local);
    }

    @Transactional
    public Local atualizar(Long id, LocalForm form, UsuarioLogado usuario) {
        Local local = buscarParaEdicao(id, usuario);
        local.atualizar(form, buscarBairro(form.getBairroId()));
        return local; // o JPA detecta a mudança e faz o UPDATE no fim da transação
    }

    @Transactional
    public void desativar(Long id, UsuarioLogado usuario) {
        buscarParaEdicao(id, usuario).desativar();
    }

    @Transactional
    public void reativar(Long id, UsuarioLogado usuario) {
        buscarParaEdicao(id, usuario).reativar();
    }

    private Bairro buscarBairro(Long id) {
        return bairros.findById(id).orElseThrow(() -> new RegraNegocioException("Bairro inválido"));
    }
}
