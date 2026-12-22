package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.local.Local;

/** Dados já convertidos (datas em UTC, entidades carregadas) que o Evento recebe. */
public record DadosEvento(
        Local local,
        Categoria categoria,
        String titulo,
        String descricao,
        Instant inicio,
        Instant fim,
        boolean gratuito,
        BigDecimal precoMinimo,
        ClassificacaoEtaria classificacaoEtaria,
        String imagemCapaUrl) {
}
