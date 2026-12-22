package br.com.agendacultural.shared;

/**
 * Violação de uma regra de negócio (ex.: fim antes do início).
 * O controller captura e mostra a mensagem no formulário.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
