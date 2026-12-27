package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.shared.RegraNegocioException;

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

    /** Regras que valem para um evento comum e para o evento base de uma série. */
    void validar() {
        // Regra 1: o fim precisa ser depois do início.
        if (!fim().isAfter(inicio())) {
            throw new RegraNegocioException("O fim do evento deve ser depois do início");
        }
        // Regra 3: evento gratuito não tem preço.
        if (gratuito() && precoMinimo() != null && precoMinimo().signum() > 0) {
            throw new RegraNegocioException("Evento gratuito não pode ter preço mínimo");
        }
        if (!gratuito() && precoMinimo() == null) {
            throw new RegraNegocioException("Informe o preço mínimo ou marque como gratuito");
        }
    }
}
