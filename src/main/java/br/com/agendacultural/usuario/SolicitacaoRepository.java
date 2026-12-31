package br.com.agendacultural.usuario;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SolicitacaoRepository extends JpaRepository<SolicitacaoOrganizador, Long> {

    /** Os mais antigos primeiro. Depois de analisar estes, os seguintes aparecem. */
    @EntityGraph(attributePaths = "usuario")
    List<SolicitacaoOrganizador> findTop50ByStatusOrderByCriadoEmAsc(StatusSolicitacao status);

    Optional<SolicitacaoOrganizador> findFirstByUsuarioIdOrderByIdDesc(Long usuarioId);

    boolean existsByUsuarioIdAndStatus(Long usuarioId, StatusSolicitacao status);

    /** Trava a linha: se dois admins decidirem juntos, o segundo já encontra o pedido analisado. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SolicitacaoOrganizador> findParaAnaliseById(Long id);
}
