package br.com.agendacultural.usuario;

import java.time.Instant;

import br.com.agendacultural.shared.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    // STRING e não ORDINAL: reordenar o enum não corrompe os dados.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Papel papel;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Usuario() {
        // exigido pelo JPA
    }

    public Usuario(String nome, String email, String senhaHash, Papel papel) {
        this.nome = nome;
        this.email = email.toLowerCase();
        this.senhaHash = senhaHash;
        this.papel = papel;
    }

    /** Só promove: quem virou admin depois de fazer o pedido continua admin. */
    void virarOrganizador() {
        if (papel == Papel.USUARIO) {
            this.papel = Papel.ORGANIZADOR;
        }
    }

    void virarAdmin() {
        this.papel = Papel.ADMIN;
    }

    /** Admin não se desativa pela tela: um engano deixaria o sistema sem ninguém para desfazer. */
    void desativar() {
        if (papel == Papel.ADMIN) {
            throw new RegraNegocioException("Uma conta de administrador não pode ser desativada");
        }
        this.ativo = false;
    }

    void reativar() {
        this.ativo = true;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public Papel getPapel() { return papel; }
    public boolean isAtivo() { return ativo; }
    public Instant getCriadoEm() { return criadoEm; }
}
