package br.com.agendacultural.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SolicitacaoForm {

    @NotBlank(message = "Informe o nome do estabelecimento ou projeto")
    @Size(max = 120, message = "Use até 120 caracteres")
    private String estabelecimento;

    @NotBlank(message = "Informe um site, Instagram ou telefone")
    @Size(max = 200, message = "Use até 200 caracteres")
    private String contato;

    @Size(max = 1000, message = "Use até 1000 caracteres")
    private String mensagem;

    public String getEstabelecimento() { return estabelecimento; }
    public void setEstabelecimento(String estabelecimento) { this.estabelecimento = estabelecimento; }
    public String getContato() { return contato; }
    public void setContato(String contato) { this.contato = contato; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
}
