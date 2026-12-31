package br.com.agendacultural.catalogo;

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
@Table(name = "bairro")
public class Bairro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cidade_id")
    private Cidade cidade;

    /** Vazio só em bairro cadastrado à mão, que não veio do IBGE. */
    @Column(name = "codigo_ibge", unique = true)
    private Long codigoIbge;

    @Column(nullable = false, length = 80)
    private String nome;

    protected Bairro() {
    }

    public Bairro(Cidade cidade, Long codigoIbge, String nome) {
        this.cidade = cidade;
        this.codigoIbge = codigoIbge;
        this.nome = nome;
    }

    void atualizarPeloIbge(long codigoIbge, String nome) {
        this.codigoIbge = codigoIbge;
        this.nome = nome;
    }

    public Long getId() { return id; }
    public Cidade getCidade() { return cidade; }
    public Long getCodigoIbge() { return codigoIbge; }
    public String getNome() { return nome; }
}
