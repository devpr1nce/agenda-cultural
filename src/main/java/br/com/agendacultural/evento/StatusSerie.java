package br.com.agendacultural.evento;

public enum StatusSerie {
    RASCUNHO("Rascunho"),
    PUBLICADA("Publicada"),
    ENCERRADA("Encerrada");

    private final String descricao;

    StatusSerie(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
