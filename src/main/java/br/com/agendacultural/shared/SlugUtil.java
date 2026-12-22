package br.com.agendacultural.shared;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** Gera textos de URL legíveis: "Forró do Bar X" vira "forro-do-bar-x". */
public final class SlugUtil {

    private SlugUtil() {
    }

    public static String gerar(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = semAcento.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "item" : slug;
    }

    /** Se o slug já existir, acrescenta -2, -3... até achar um livre. */
    public static String unico(String base, Predicate<String> jaExiste) {
        String candidato = base;
        int sufixo = 2;
        while (jaExiste.test(candidato)) {
            candidato = base + "-" + sufixo++;
        }
        return candidato;
    }
}
