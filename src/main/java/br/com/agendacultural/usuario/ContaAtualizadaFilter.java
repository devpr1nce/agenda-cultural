package br.com.agendacultural.usuario;

import java.io.IOException;
import java.util.stream.Stream;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * A sessão guarda uma cópia do usuário feita no login. Este filtro compara a cópia com o banco
 * e encerra a sessão se a conta foi desativada, apagada ou mudou de papel, senha ou outro dado.
 */
public class ContaAtualizadaFilter extends OncePerRequestFilter {

    private static final RequestMatcher ARQUIVOS = new OrRequestMatcher(Stream.of("/css/**", "/js/**", "/fonts/**", "/img/**", "/assets/**").<RequestMatcher>map(PathPatternRequestMatcher.withDefaults()::matcher).toList());

    private final UsuarioRepository usuarios;
    private final SessaoEncerrada aoEncerrar;

    /** Como avisar: as páginas voltam ao login, e a API responde 401. */
    @FunctionalInterface
    public interface SessaoEncerrada {
        void responder(HttpServletRequest request, HttpServletResponse response) throws IOException;
    }

    public ContaAtualizadaFilter(UsuarioRepository usuarios, SessaoEncerrada aoEncerrar) {
        this.usuarios = usuarios;
        this.aoEncerrar = aoEncerrar;
    }

    /** Arquivos públicos são muitos por página e não mudam conforme a conta. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return ARQUIVOS.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof UsuarioLogado naSessao && mudou(naSessao)) {
            new SecurityContextLogoutHandler().logout(request, response, autenticacao);
            aoEncerrar.responder(request, response);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean mudou(UsuarioLogado naSessao) {
        // UsuarioLogado é um record: equals compara todos os campos.
        return usuarios.findById(naSessao.id())
                .map(UsuarioLogado::de)
                .filter(atual -> atual.isEnabled() && atual.equals(naSessao))
                .isEmpty();
    }
}
