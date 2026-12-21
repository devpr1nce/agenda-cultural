package br.com.agendacultural.evento;

public enum Periodo {
    PROXIMOS("Próximos"),
    HOJE("Hoje"),
    AMANHA("Amanhã"),
    FIM_DE_SEMANA("Fim de semana");

    private final String descricao;

    Periodo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
