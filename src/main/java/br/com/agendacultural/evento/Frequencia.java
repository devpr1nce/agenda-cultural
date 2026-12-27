package br.com.agendacultural.evento;

public enum Frequencia {
    SEMANAL("Semanal", 1),
    QUINZENAL("Quinzenal", 2);

    private final String descricao;
    private final int semanas;

    Frequencia(String descricao, int semanas) {
        this.descricao = descricao;
        this.semanas = semanas;
    }

    public String getDescricao() {
        return descricao;
    }

    public int getSemanas() {
        return semanas;
    }
}
