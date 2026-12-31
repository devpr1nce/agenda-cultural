package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.agendacultural.catalogo.CatalogoApiController.CategoriaResposta;
import io.swagger.v3.oas.annotations.media.Schema;

/** O que um card de evento mostra. Datas em UTC; precoMinimo é nulo quando a entrada é gratuita. */
public record EventoResumo(
        String slug,
        String titulo,
        Instant inicio,
        Instant fim,
        StatusEvento status,
        boolean gratuito,
        @Schema(nullable = true) BigDecimal precoMinimo,
        @Schema(nullable = true) String imagemCapaUrl,
        CategoriaResposta categoria,
        LocalDoEvento local) {

    public record LocalDoEvento(String slug, String nome, String bairro) {
    }

    public static EventoResumo de(Evento e) {
        return new EventoResumo(e.getSlug(), e.getTitulo(), e.getInicio(), e.getFim(), e.getStatus(), e.isGratuito(),
                e.getPrecoMinimo(), e.getImagemCapaUrl(), CategoriaResposta.de(e.getCategoria()),
                new LocalDoEvento(e.getLocal().getSlug(), e.getLocal().getNome(), e.getLocal().getBairro().getNome()));
    }
}
