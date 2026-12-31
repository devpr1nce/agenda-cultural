package br.com.agendacultural.config;

import br.com.agendacultural.usuario.ContaAtualizadaFilter;
import br.com.agendacultural.usuario.LimiteTentativas;
import br.com.agendacultural.usuario.LimiteTentativasFilter;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Login por sessão (formulário + cookie JSESSIONID).
 * CSRF fica ligado: o Thymeleaf coloca o token em todo form com th:action.
 */
@Configuration
public class SecurityConfig {

    /**
     * Só carrega código e estilo do próprio site: um script injetado não executa.
     * As capas dos eventos podem vir de qualquer endereço, por isso img-src é mais aberto.
     */
    private static final String POLITICA_DE_CONTEUDO = String.join("; ",
            "default-src 'self'", "img-src 'self' http: https:", "object-src 'none'",
            "base-uri 'self'", "form-action 'self'", "frame-ancestors 'none'");

    private static final RequestMatcher API = PathPatternRequestMatcher.withDefaults().matcher("/api/**");

    /** Leituras abertas a qualquer visitante. O resto da API exige login. */
    private static final String[] API_PUBLICA = {"/api/v1/site", "/api/v1/vitrine", "/api/v1/eventos/**",
            "/api/v1/locais/**", "/api/v1/categorias", "/api/v1/bairros", "/api/v1/sessao", "/api/v1/csrf"};

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, LimiteTentativas limite, UsuarioRepository usuarios,
                                    RespostaDeAcessoApi respostaApi) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/eventos/**", "/locais/**",
                        "/login", "/registro", "/css/**", "/js/**", "/fonts/**", "/img/**", "/assets/**",
                        "/error").permitAll()
                .requestMatchers(HttpMethod.GET, API_PUBLICA).permitAll()
                .requestMatchers(HttpMethod.DELETE, "/api/v1/sessao").permitAll()
                // Documentação da API: fora do perfil dev, o springdoc fica desligado e estes endereços não existem.
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/organizador/**").hasAnyRole("ORGANIZADOR", "ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/eventos", false)
                .permitAll())
            // A última linha é necessária: sem ela, quem não pede HTML explicitamente cairia na resposta da API.
            .exceptionHandling(erros -> erros
                .defaultAuthenticationEntryPointFor(respostaApi, API)
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"), AnyRequestMatcher.INSTANCE)
                .accessDeniedHandler((request, response, e) ->
                        (API.matches(request) ? respostaApi : new AccessDeniedHandlerImpl()).handle(request, response, e)))
            // Não são @Component: o Spring Boot os registraria uma segunda vez, fora desta cadeia.
            .addFilterBefore(new LimiteTentativasFilter(limite), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new ContaAtualizadaFilter(usuarios, (request, response) -> {
                if (API.matches(request)) {
                    respostaApi.sessaoEncerrada(response);
                } else {
                    response.sendRedirect(request.getContextPath() + "/login?encerrada");
                }
            }), AuthorizationFilter.class)
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLITICA_DE_CONTEUDO))
                .referrerPolicy(r -> r.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                // Sem subdomínios: outro site no mesmo domínio pode ainda não ter HTTPS.
                .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(false)))
            .logout(logout -> logout
                .logoutSuccessUrl("/eventos?saiu")
                .permitAll());
        return http.build();
    }

    /**
     * Mantém as regras padrão do Spring Security e recusa também o caractere nulo nos parâmetros.
     * O PostgreSQL não o aceita em textos, então barrar aqui protege todas as consultas e formulários.
     */
    @Bean
    StrictHttpFirewall httpFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedParameterValues(valor -> valor == null || valor.indexOf('\0') < 0);
        return firewall;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
