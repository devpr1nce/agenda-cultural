package br.com.agendacultural.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cidade")
public class Cidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código do município no IBGE, com 7 dígitos. Ex.: 2704302 = Maceió. */
    @Column(name = "codigo_ibge", nullable = false, unique = true)
    private Integer codigoIbge;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 2)
    private String uf;

    protected Cidade() {
    }

    public Cidade(int codigoIbge, String nome, String uf) {
        this.codigoIbge = codigoIbge;
        this.nome = nome;
        this.uf = uf;
    }

    public Long getId() { return id; }
    public Integer getCodigoIbge() { return codigoIbge; }
    public String getNome() { return nome; }
    public String getUf() { return uf; }
}
