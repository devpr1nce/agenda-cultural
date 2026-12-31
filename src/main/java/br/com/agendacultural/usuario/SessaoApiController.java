package br.com.agendacultural.usuario;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Entrar, sair e saber quem está logado. */
@RestController
@RequestMapping("/api/v1")
public class SessaoApiController {

    private final LoginService login;

    public SessaoApiController(LoginService login) {
        this.login = login;
    }

    public record LoginPedido(@NotBlank(message = "Informe seu e-mail") String email,
                              @NotBlank(message = "Informe sua senha") String senha) {
    }

    /** Nulo para visitante: responder 401 encheria o console do navegador de erros em toda visita. */
    public record SessaoResposta(@Schema(nullable = true) UsuarioDaSessao usuario) {
    }

    /** Só o que o menu mostra. O e-mail e o id não saem daqui. */
    public record UsuarioDaSessao(String nome, Papel papel) {
    }

    public record CsrfResposta(String cabecalho, String token) {
    }

    @GetMapping("/sessao")
    public SessaoResposta sessao(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        return new SessaoResposta(usuario == null ? null : new UsuarioDaSessao(usuario.nome(), usuario.papel()));
    }

    @PostMapping("/sessao")
    public SessaoResposta entrar(@Valid @RequestBody LoginPedido pedido, HttpServletRequest request,
                                 HttpServletResponse response) {
        return sessao(login.entrar(pedido.email(), pedido.senha(), request, response));
    }

    /** Pedido só antes de escrever, porque cria uma sessão. O token vai no cabeçalho indicado. */
    @GetMapping("/csrf")
    public CsrfResposta csrf(@Parameter(hidden = true) CsrfToken token) {
        return new CsrfResposta(token.getHeaderName(), token.getToken());
    }

    @DeleteMapping("/sessao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sair(HttpServletRequest request, HttpServletResponse response,
                     @Parameter(hidden = true) Authentication autenticacao) {
        new SecurityContextLogoutHandler().logout(request, response, autenticacao);
    }
}
