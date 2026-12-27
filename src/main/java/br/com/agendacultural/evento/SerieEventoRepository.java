package br.com.agendacultural.evento;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SerieEventoRepository extends JpaRepository<SerieEvento, Long> {

    /**
     * SELECT ... FOR UPDATE: quem chega depois espera a transação atual terminar e então lê
     * proxima_data já atualizada. Assim duas instâncias não geram a mesma data.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SerieEvento s WHERE s.id = :id")
    Optional<SerieEvento> buscarComBloqueio(Long id);

    @EntityGraph(attributePaths = "local")
    List<SerieEvento> findByLocalOrganizadorIdOrderByTituloAscIdAsc(Long organizadorId);

    @EntityGraph(attributePaths = "local")
    List<SerieEvento> findAllByOrderByTituloAscIdAsc();

    /** Séries publicadas que ainda têm data a gerar antes do fim da janela. */
    @Query("""
            SELECT s.id FROM SerieEvento s
             WHERE s.status = br.com.agendacultural.evento.StatusSerie.PUBLICADA
               AND s.proximaData < :fimDaJanela AND s.proximaData <= s.dataLimite
               AND s.local.ativo = true
             ORDER BY s.id
            """)
    List<Long> buscarIdsACompletar(LocalDate fimDaJanela);
}
