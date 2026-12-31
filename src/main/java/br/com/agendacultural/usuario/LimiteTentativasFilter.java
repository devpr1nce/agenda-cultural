package br.com.agendacultural.usuario;

import java.io.IOException;
import java.time.Duration;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** Recusa com 429 os envios de login e cadastro que passaram do limite, antes de conferir a senha. */
public class LimiteTentativasFilter extends OncePerRequestFilter {

    private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/login");
    private static final RequestMatcher CADASTRO =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/registro");

    private final LimiteTentativas limite;

    public LimiteTentativasFilter(LimiteTentativas limite) {
        this.limite = limite;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        if (LOGIN.matches(request) && !limite.permiteLogin(request.getParameter("email"), ip)) {
            recusar(response, LimiteTentativas.PRAZO_LOGIN);
        } else if (CADASTRO.matches(request) && !limite.permiteCadastro(ip)) {
            recusar(response, LimiteTentativas.PRAZO_CADASTRO);
        } else {
            chain.doFilter(request, response);
        }
    }

    private static void recusar(HttpServletResponse response, Duration espera) throws IOException {
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(espera.toSeconds()));
        response.sendError(HttpStatus.TOO_MANY_REQUESTS.value());
    }
}
