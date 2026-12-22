package br.com.agendacultural.evento;

public enum StatusEvento {
    RASCUNHO("Rascunho"),
    PUBLICADO("Publicado"),
    CANCELADO("Cancelado"),
    ENCERRADO("Encerrado");

    private final String descricao;

    StatusEvento(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
