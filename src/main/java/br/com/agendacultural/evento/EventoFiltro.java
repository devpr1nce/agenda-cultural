package br.com.agendacultural.evento;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;

/** Parâmetros da URL da agenda: /eventos?periodo=HOJE&categoriaId=1&q=forró */
public class EventoFiltro {

    /** Bem acima do uso real. Sem um teto, página x tamanho estoura o int da consulta. */
    private static final int PAGINA_MAXIMA = 10_000;

    private Periodo periodo = Periodo.PROXIMOS;
    private Long categoriaId;
    private Long bairroId;
    private boolean gratuito;
    @Digits(integer = 8, fraction = 2)
    private BigDecimal precoMax;
    private String q;
    private int pagina;

    public Periodo getPeriodo() { return periodo; }
    public void setPeriodo(Periodo periodo) { this.periodo = periodo == null ? Periodo.PROXIMOS : periodo; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public boolean isGratuito() { return gratuito; }
    public void setGratuito(boolean gratuito) { this.gratuito = gratuito; }
    public BigDecimal getPrecoMax() { return precoMax; }
    public void setPrecoMax(BigDecimal precoMax) { this.precoMax = precoMax; }
    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    /** Algum filtro além do padrão? Usado para mostrar o link "Limpar filtros". */
    public boolean isAtivo() {
        return periodo != Periodo.PROXIMOS || categoriaId != null || bairroId != null
                || gratuito || precoMax != null || (q != null && !q.isBlank());
    }

    public int getPagina() { return pagina; }
    public void setPagina(int pagina) { this.pagina = Math.clamp(pagina, 0, PAGINA_MAXIMA); }
}
