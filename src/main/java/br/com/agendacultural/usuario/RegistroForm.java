package br.com.agendacultural.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistroForm {

    @NotBlank(message = "Informe seu nome")
    @Size(max = 120, message = "Use até 120 caracteres")
    private String nome;

    @NotBlank(message = "Informe seu e-mail")
    @Email(message = "E-mail inválido")
    @Size(max = 160, message = "Use até 160 caracteres")
    private String email;

    @NotBlank(message = "Informe uma senha")
    @Size(min = 8, message = "A senha precisa ter pelo menos 8 caracteres")
    // Limite do BCrypt, que conta bytes e não caracteres.
    @MaxBytes(value = 72, message = "Senha longa demais. Use até 72 caracteres; letras com acento e emojis contam mais de um")
    private String senha;

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
