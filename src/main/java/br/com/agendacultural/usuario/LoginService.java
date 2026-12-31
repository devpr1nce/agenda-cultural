package br.com.agendacultural.usuario;
import java.util.List;

import br.com.agendacultural.shared.TentativasDemaisException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Service;

/** Confere a senha e abre a sessão. Faz pela API o que o formLogin do Spring Security faria em um formulário. */
@Service
public class LoginService {

    private final AuthenticationManager autenticador;
    private final LimiteTentativas limite;
    private final SecurityContextRepository contextos = new HttpSessionSecurityContextRepository();

    /** Identificador e token CSRF novos: quem conhecia os de antes do login não aproveita a sessão. */
    private final SessionAuthenticationStrategy renovarSessao = new CompositeSessionAuthenticationStrategy(List.of(
            new ChangeSessionIdAuthenticationStrategy(),
            new CsrfAuthenticationStrategy(new HttpSessionCsrfTokenRepository())));

    public LoginService(AuthenticationManager autenticador, LimiteTentativas limite) {
        this.autenticador = autenticador;
        this.limite = limite;
    }

    public UsuarioLogado entrar(String email, String senha, HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        if (!limite.permiteLogin(email, ip)) {
            throw new TentativasDemaisException(LimiteTentativas.PRAZO_LOGIN);
        }
        Authentication autenticacao = autenticador.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email.trim(), senha));
        limite.loginCerto(email, ip);

        renovarSessao.onAuthentication(autenticacao, request, response);
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacao);
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, request, response);
        return (UsuarioLogado) autenticacao.getPrincipal();
    }
}
