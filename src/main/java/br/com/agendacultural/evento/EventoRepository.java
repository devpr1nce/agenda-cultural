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
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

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

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria", "serie"})
    Optional<Evento> findBySlugAndStatusInAndLocalAtivoTrue(String slug, Collection<StatusEvento> status);

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    Optional<Evento> findWithRelacionamentosById(Long id);

    @EntityGraph(attributePaths = {"local", "local.bairro", "categoria"})
    List<Evento> findByLocalIdAndStatusInAndFimAfterOrderByInicioAsc(
            Long localId, Collection<StatusEvento> status, Instant depoisDe);

    @EntityGraph(attributePaths = {"local", "categoria", "serie"})
    List<Evento> findByLocalOrganizadorIdOrderByInicioDesc(Long organizadorId);

    @EntityGraph(attributePaths = {"local", "categoria", "serie"})
    List<Evento> findAllByOrderByInicioDesc();

    List<Evento> findBySerieIdOrderByInicioAsc(Long serieId);

    /**
     * Um único UPDATE, sem carregar os eventos na memória. O WHERE só pega publicados,
     * então rodar de novo (ou em duas instâncias ao mesmo tempo) não causa efeito extra.
     * UPDATE direto não dispara o @PreUpdate, por isso atualizadoEm é preenchido aqui.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Evento e
               SET e.status = br.com.agendacultural.evento.StatusEvento.ENCERRADO, e.atualizadoEm = :agora
             WHERE e.status = br.com.agendacultural.evento.StatusEvento.PUBLICADO AND e.fim <= :agora
            """)
    int encerrarTerminadosAte(Instant agora);
}
