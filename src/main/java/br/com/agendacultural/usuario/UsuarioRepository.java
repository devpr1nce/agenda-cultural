package br.com.agendacultural.usuario;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPapel(Papel papel);

    /**
     * Trava a linha até o fim da transação. O JPA grava todas as colunas juntas: sem a trava,
     * quem muda o papel poderia regravar o "ativo" antigo por cima de uma desativação.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findParaAlterarById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findParaAlterarByEmailIgnoreCase(String email);
}
