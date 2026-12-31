package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;


import jakarta.persistence.criteria.Join;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.shared.BuscaTexto;
import org.springframework.data.jpa.domain.Specification;

/**
 * Cada filtro é uma peça pequena. O service junta só as que o usuário usou.
 * Isso evita dezenas de métodos findByCategoriaAndBairroAndGratuito...
 */
final class EventoSpecs {

    private EventoSpecs() {
    }

    /** Público vê publicados e cancelados (regra 9), só de locais ativos. */
    static Specification<Evento> visivelNaAgenda() {
        return (root, query, cb) -> {
            Join<Evento, Local> local = root.join("local");
            return cb.and(
                    root.get("status").in(EnumSet.of(StatusEvento.PUBLICADO, StatusEvento.CANCELADO)),
                    cb.isTrue(local.get("ativo")));
        };
    }

    static Specification<Evento> publicado() {
        return (root, query, cb) -> cb.equal(root.get("status"), StatusEvento.PUBLICADO);
    }

    static Specification<Evento> comImagem() {
        return (root, query, cb) -> cb.notEqual(cb.coalesce(root.get("imagemCapaUrl"), ""), "");
    }

    /** Eventos que acontecem (mesmo que em parte) dentro do intervalo [de, ate). */
    static Specification<Evento> noIntervalo(Instant de, Instant ate) {
        return (root, query, cb) -> cb.and(
                cb.greaterThan(root.get("fim"), de),
                cb.lessThan(root.get("inicio"), ate));
    }

    static Specification<Evento> terminaDepoisDe(Instant instante) {
        return (root, query, cb) -> cb.greaterThan(root.get("fim"), instante);
    }

    static Specification<Evento> daCategoria(Long categoriaId) {
        return (root, query, cb) -> cb.equal(root.get("categoria").get("id"), categoriaId);
    }

    static Specification<Evento> doBairro(Long bairroId) {
        return (root, query, cb) -> cb.equal(root.get("local").get("bairro").get("id"), bairroId);
    }

    static Specification<Evento> gratuito() {
        return (root, query, cb) -> cb.isTrue(root.get("gratuito"));
    }

    static Specification<Evento> precoAte(BigDecimal max) {
        return (root, query, cb) -> cb.or(
                cb.isTrue(root.get("gratuito")),
                cb.lessThanOrEqualTo(root.get("precoMinimo"), max));
    }

    /** Busca no título e no nome do local. */
    static Specification<Evento> contendoTexto(String texto) {
        return (root, query, cb) -> cb.or(
                BuscaTexto.contem(cb, root.get("titulo"), texto),
                BuscaTexto.contem(cb, root.get("local").get("nome"), texto));
    }
}
