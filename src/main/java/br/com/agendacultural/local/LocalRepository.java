package br.com.agendacultural.local;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalRepository extends JpaRepository<Local, Long> {

    boolean existsBySlug(String slug);

    // @EntityGraph traz o bairro na mesma consulta e evita o problema N+1.
    @EntityGraph(attributePaths = "bairro")
    List<Local> findByAtivoTrueOrderByNomeAsc();

    @EntityGraph(attributePaths = "bairro")
    List<Local> findByAtivoTrueAndBairroIdOrderByNomeAsc(Long bairroId);

    @EntityGraph(attributePaths = "bairro")
    Optional<Local> findBySlugAndAtivoTrue(String slug);

    @EntityGraph(attributePaths = "bairro")
    List<Local> findByOrganizadorIdOrderByNomeAsc(Long organizadorId);

    @EntityGraph(attributePaths = "bairro")
    List<Local> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = "bairro")
    Optional<Local> findWithBairroById(Long id);
}
