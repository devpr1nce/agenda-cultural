package br.com.agendacultural.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BairroRepository extends JpaRepository<Bairro, Long> {

    List<Bairro> findByCidadeCodigoIbgeOrderByNomeAsc(int codigoIbge);
}
