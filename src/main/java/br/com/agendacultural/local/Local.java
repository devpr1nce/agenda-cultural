package br.com.agendacultural.local;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.agendacultural.catalogo.Bairro;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "local")
public class Local {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 140)
    private String slug;

    private String descricao;

    @Column(nullable = false, length = 200)
    private String endereco;

    // LAZY: o bairro só é carregado quando alguém pede (ou via @EntityGraph).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bairro_id")
    private Bairro bairro;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(length = 20)
    private String telefone;

    @Column(length = 80)
    private String instagram;

    @Column(length = 200)
    private String site;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizador_id")
    private Usuario organizador;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Local() {
    }

    public Local(Usuario organizador, String slug) {
        this.organizador = organizador;
        this.slug = slug;
    }

    /** Regra de posse: só o dono do local (ou um admin) pode editá-lo. */
    public boolean podeSerEditadoPor(UsuarioLogado usuario) {
        return usuario.isAdmin() || organizador.getId().equals(usuario.id());
    }

    public void atualizar(LocalForm form, Bairro bairro) {
        this.nome = form.getNome().trim();
        this.descricao = form.getDescricao();
        this.endereco = form.getEndereco().trim();
        this.bairro = bairro;
        this.latitude = form.getLatitude();
        this.longitude = form.getLongitude();
        this.telefone = form.getTelefone();
        this.instagram = form.getInstagram();
        this.site = form.getSite();
    }

    /** Exclusão lógica: preserva eventos, favoritos e histórico. */
    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getSlug() { return slug; }
    public String getDescricao() { return descricao; }
    public String getEndereco() { return endereco; }
    public Bairro getBairro() { return bairro; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getTelefone() { return telefone; }
    public String getInstagram() { return instagram; }
    public String getSite() { return site; }
    public Usuario getOrganizador() { return organizador; }
    public boolean isAtivo() { return ativo; }
    public Instant getCriadoEm() { return criadoEm; }
}
