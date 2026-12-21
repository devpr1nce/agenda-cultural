package br.com.agendacultural.usuario;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * O que fica guardado na sessão depois do login.
 * Guardamos só o necessário (id, nome, papel), não a entidade JPA inteira.
 * Nos controllers: @AuthenticationPrincipal UsuarioLogado usuario
 */
public record UsuarioLogado(Long id, String nome, String email, String senhaHash,
                            Papel papel, boolean ativo) implements UserDetails {

    public static UsuarioLogado de(Usuario u) {
        return new UsuarioLogado(u.getId(), u.getNome(), u.getEmail(), u.getSenhaHash(),
                u.getPapel(), u.isAtivo());
    }

    public boolean isAdmin() {
        return papel == Papel.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // O Spring espera o prefixo ROLE_ para hasRole("ADMIN") funcionar.
        return List.of(new SimpleGrantedAuthority("ROLE_" + papel.name()));
    }

    @Override
    public String getPassword() { return senhaHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isEnabled() { return ativo; }
}
