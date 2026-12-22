package br.com.agendacultural.evento;

public enum ClassificacaoEtaria {
    LIVRE("Livre"),
    DEZ("10 anos"),
    DOZE("12 anos"),
    CATORZE("14 anos"),
    DEZESSEIS("16 anos"),
    DEZOITO("18 anos");

    private final String descricao;

    ClassificacaoEtaria(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
