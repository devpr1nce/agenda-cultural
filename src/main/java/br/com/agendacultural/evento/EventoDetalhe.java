package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import br.com.agendacultural.catalogo.CatalogoApiController.CategoriaResposta;
import io.swagger.v3.oas.annotations.media.Schema;

/** A página de um evento. Os mesmos dados, e nas mesmas condições, de templates/eventos/detalhe.html. */
public record EventoDetalhe(
        String slug,
        String titulo,
        @Schema(nullable = true) String descricao,
        Instant inicio,
        Instant fim,
        /* Data original, só em evento publicado que mudou de dia ou horário. */
        @Schema(nullable = true) Instant remarcadoDe,
        StatusEvento status,
        boolean gratuito,
        @Schema(nullable = true) BigDecimal precoMinimo,
        String classificacao,
        @Schema(nullable = true) String imagemCapaUrl,
        CategoriaResposta categoria,
        LocalComEndereco local,
        /* Só em data de uma série publicada. */
        @Schema(nullable = true) Repeticao repeticao) {

    public record LocalComEndereco(String slug, String nome, String bairro, String endereco) {
    }

    /** Ex.: "Semanal, quinta-feira às 20:00", até a data limite. */
    public record Repeticao(String descricao, LocalDate ate) {
    }

    static EventoDetalhe de(Evento e) {
        var local = e.getLocal();
        var serie = e.getSerie();
        return new EventoDetalhe(e.getSlug(), e.getTitulo(), e.getDescricao(), e.getInicio(), e.getFim(),
                e.getStatus() == StatusEvento.PUBLICADO ? e.getRemarcadoDe() : null,
                e.getStatus(), e.isGratuito(), e.getPrecoMinimo(), e.getClassificacaoEtaria().getDescricao(),
                e.getImagemCapaUrl(), CategoriaResposta.de(e.getCategoria()),
                new LocalComEndereco(local.getSlug(), local.getNome(), local.getBairro().getNome(), local.getEndereco()),
                serie != null && serie.isPublicada() ? new Repeticao(serie.getRepeticao(), serie.getDataLimite()) : null);
    }
}
