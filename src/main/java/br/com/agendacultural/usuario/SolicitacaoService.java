package br.com.agendacultural.usuario;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import br.com.agendacultural.auditoria.Auditoria;
import br.com.agendacultural.auditoria.AuditoriaRepository;
import br.com.agendacultural.shared.RecursoNaoEncontradoException;
import br.com.agendacultural.shared.RegraNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Pedido para virar organizador: quem pede e quem analisa. */
@Service
@Transactional(readOnly = true)
public class SolicitacaoService {

    private static final int TAMANHO_MAXIMO_MOTIVO = 500;
    private static final String JA_EM_ANALISE = "Você já tem um pedido em análise";

    private final SolicitacaoRepository solicitacoes;
    private final UsuarioRepository usuarios;
    private final AuditoriaRepository auditoria;
    private final Clock clock;

    public SolicitacaoService(SolicitacaoRepository solicitacoes, UsuarioRepository usuarios,
                              AuditoriaRepository auditoria, Clock clock) {
        this.solicitacoes = solicitacoes;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    public Optional<SolicitacaoOrganizador> ultimaDe(UsuarioLogado usuario) {
        return solicitacoes.findFirstByUsuarioIdOrderByIdDesc(usuario.id());
    }

    @Transactional
    public void solicitar(SolicitacaoForm form, UsuarioLogado logado) {
        if (solicitacoes.existsByUsuarioIdAndStatus(logado.id(), StatusSolicitacao.PENDENTE)) {
            throw new RegraNegocioException(JA_EM_ANALISE);
        }
        try {
            solicitacoes.saveAndFlush(new SolicitacaoOrganizador(buscar(logado.id()), form, clock.instant()));
        } catch (DataIntegrityViolationException e) {
            // Dois envios ao mesmo tempo passam pela conferência acima; o índice único barra o segundo.
            throw new RegraNegocioException(JA_EM_ANALISE);
        }
    }

    public List<SolicitacaoOrganizador> pendentes() {
        return solicitacoes.findTop50ByStatusOrderByCriadoEmAsc(StatusSolicitacao.PENDENTE);
    }

    @Transactional
    public void aprovar(Long id, UsuarioLogado admin) {
        SolicitacaoOrganizador pedido = paraAnalise(id);
        // Carrega a conta já travada: se estiver sendo desativada agora, espera e enxerga o resultado.
        usuarios.findParaAlterarById(pedido.getUsuario().getId());
        pedido.aprovar(buscar(admin.id()), clock.instant());
        auditoria.save(new Auditoria(admin.id(), "APROVAR_ORGANIZADOR", "SOLICITACAO", id));
    }

    @Transactional
    public void rejeitar(Long id, String motivo, UsuarioLogado admin) {
        if (motivo != null && motivo.length() > TAMANHO_MAXIMO_MOTIVO) {
            throw new RegraNegocioException("O motivo pode ter até " + TAMANHO_MAXIMO_MOTIVO + " caracteres");
        }
        paraAnalise(id).rejeitar(buscar(admin.id()), motivo, clock.instant());
        auditoria.save(new Auditoria(admin.id(), "REJEITAR_ORGANIZADOR", "SOLICITACAO", id));
    }

    private SolicitacaoOrganizador paraAnalise(Long id) {
        return solicitacoes.findParaAnaliseById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado"));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }
}
