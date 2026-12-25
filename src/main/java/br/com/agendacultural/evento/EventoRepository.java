package br.com.agendacultural.evento;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

    boolean existsBySlug(String slug);

    boolean existsByLocalIdAndTituloAndFimAfter(Long localId, String titulo, Instant depoisDe);

    /**
     * Sobrescrevemos o findAll das Specifications só para pendurar o @EntityGraph:
     * local, bairro e categoria vêm num único SELECT com JOIN, sem N+1.
     * Seguro com paginação porque são relações "para um" (ManyToOne).
     */
    @Override
    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    Page<Evento> findAll(Specification<Evento> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    Optional<Evento> findBySlugAndStatusIn(String slug, Collection<StatusEvento> status);

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    Optional<Evento> findWithRelacionamentosById(Long id);

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    List<Evento> findByLocalIdAndStatusInAndFimAfterOrderByInicioAsc(
            Long localId, Collection<StatusEvento> status, Instant depoisDe);

    @EntityGraph(attributePaths = {"local", "categoria"})
    List<Evento> findByLocalOrganizadorIdOrderByInicioDesc(Long organizadorId);

    @EntityGraph(attributePaths = {"local", "categoria"})
    List<Evento> findAllByOrderByInicioDesc();
}
