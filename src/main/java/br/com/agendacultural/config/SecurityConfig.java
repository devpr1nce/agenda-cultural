package br.com.agendacultural.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.StrictHttpFirewall;

/**
 * Login por sessão (formulário + cookie JSESSIONID).
 * CSRF fica ligado: o Thymeleaf coloca o token em todo form com th:action.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/eventos/**", "/locais/**",
                        "/login", "/registro", "/css/**", "/fonts/**", "/img/**", "/error").permitAll()
                .requestMatchers("/organizador/**").hasAnyRole("ORGANIZADOR", "ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/eventos", false)
                .permitAll())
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
