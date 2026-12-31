package br.com.agendacultural.usuario;

public enum Papel {
    USUARIO("Usuário"),
    ORGANIZADOR("Organizador"),
    ADMIN("Administrador");

    private final String descricao;

    Papel(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() { return descricao; }
}
