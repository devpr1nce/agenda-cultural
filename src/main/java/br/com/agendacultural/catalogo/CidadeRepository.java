package br.com.agendacultural.catalogo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CidadeRepository extends JpaRepository<Cidade, Long> {

    Optional<Cidade> findByCodigoIbge(int codigoIbge);
}
