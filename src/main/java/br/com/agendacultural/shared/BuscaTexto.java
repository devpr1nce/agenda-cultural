package br.com.agendacultural.shared;

import java.text.Normalizer;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

/** Busca por parte do texto, sem diferenciar maiúsculas nem acentos. */
public final class BuscaTexto {

    private BuscaTexto() {
    }

    /** unaccent() é uma função do PostgreSQL (migration V6). */
    public static Predicate contem(CriteriaBuilder cb, Expression<String> campo, String texto) {
        String semAcento = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        // Escapa % e _ para o usuário não montar padrões de LIKE
        String padrao = "%" + semAcento.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return cb.like(cb.function("unaccent", String.class, cb.lower(campo)), padrao, '\\');
    }
}
