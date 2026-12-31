package br.com.agendacultural.usuario;

import java.time.Instant;

import br.com.agendacultural.shared.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Pedido de um usuário para poder cadastrar locais e eventos. */
@Entity
@Table(name = "solicitacao_organizador")
public class SolicitacaoOrganizador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 120)
    private String estabelecimento;

    @Column(nullable = false, length = 200)
    private String contato;

    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSolicitacao status = StatusSolicitacao.PENDENTE;

    @Column(name = "motivo_rejeicao")
    private String motivoRejeicao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analisado_por")
    private Usuario analisadoPor;

    @Column(name = "analisado_em")
    private Instant analisadoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected SolicitacaoOrganizador() {
    }

    public SolicitacaoOrganizador(Usuario usuario, SolicitacaoForm form, Instant agora) {
        if (usuario.getPapel() != Papel.USUARIO) {
            throw new RegraNegocioException("Sua conta já pode divulgar eventos");
        }
        this.usuario = usuario;
        this.estabelecimento = form.getEstabelecimento().trim();
        this.contato = form.getContato().trim();
        this.mensagem = form.getMensagem();
        this.criadoEm = agora;
    }

    public void aprovar(Usuario admin, Instant agora) {
        if (!usuario.isAtivo()) {
            throw new RegraNegocioException("A conta de quem pediu está desativada");
        }
        analisar(StatusSolicitacao.APROVADA, admin, agora);
        usuario.virarOrganizador();
    }

    public void rejeitar(Usuario admin, String motivo, Instant agora) {
        analisar(StatusSolicitacao.REJEITADA, admin, agora);
        this.motivoRejeicao = motivo == null || motivo.isBlank() ? null : motivo.trim();
    }

    private void analisar(StatusSolicitacao novo, Usuario admin, Instant agora) {
        if (status != StatusSolicitacao.PENDENTE) {
            throw new RegraNegocioException("Este pedido já foi analisado");
        }
        this.status = novo;
        this.analisadoPor = admin;
        this.analisadoEm = agora;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getEstabelecimento() { return estabelecimento; }
    public String getContato() { return contato; }
    public String getMensagem() { return mensagem; }
    public StatusSolicitacao getStatus() { return status; }
    public String getMotivoRejeicao() { return motivoRejeicao; }
    public Usuario getAnalisadoPor() { return analisadoPor; }
    public Instant getAnalisadoEm() { return analisadoEm; }
    public Instant getCriadoEm() { return criadoEm; }
}
