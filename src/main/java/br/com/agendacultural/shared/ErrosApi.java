package br.com.agendacultural.shared;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Erros da API no formato Problem Details (RFC 9457). As páginas HTML continuam com templates/error. */
@RestControllerAdvice(annotations = RestController.class)
public class ErrosApi extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrosApi.class);
    private static final String VALOR_INVALIDO = "Valor inválido";

    /** Um campo recusado e o motivo, para a tela mostrar ao lado dele. */
    public record CampoInvalido(String campo, String mensagem) {
    }

    @ExceptionHandler
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail regraDeNegocio(RegraNegocioException e) {
        return problema(HttpStatus.CONFLICT, "Operação não permitida", e.getMessage());
    }

    /** A mesma resposta para e-mail que não existe, senha errada e conta desativada, para não revelar quem tem conta. */
    @ExceptionHandler({BadCredentialsException.class, AccountStatusException.class})
    ProblemDetail loginRecusado() {
        return problema(HttpStatus.UNAUTHORIZED, "Login recusado", "E-mail ou senha inválidos");
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> tentativasDemais(TentativasDemaisException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getEspera().toSeconds()))
                .body(problema(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas", e.getMessage()));
    }

    @ExceptionHandler
    ProblemDetail semPermissao(AccessDeniedException e) {
        return problema(HttpStatus.FORBIDDEN, "Sem permissão", "Você não tem permissão para fazer isso");
    }

    /** O firewall do Spring Security só confere um parâmetro quando ele é lido, já dentro do controller. */
    @ExceptionHandler
    ProblemDetail pedidoRecusado(RequestRejectedException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "O pedido tem caracteres que não são aceitos");
    }

    @ExceptionHandler
    ProblemDetail inesperado(Exception e) {
        log.error("Erro inesperado na API", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno", "Algo deu errado. Tente de novo em instantes");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(e, camposInvalidos(e.getFieldErrors().stream()
                .map(f -> new CampoInvalido(f.getField(), mensagem(f))).toList()), headers, status, request);
    }

    /** Corpo que não é JSON ou que tem um texto recusado (veja TextoDoJson). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(e, problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Não foi possível ler os dados enviados"), headers, status, request);
    }

    /** Parâmetro solto da URL, como ?bairroId=abc. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(e, camposInvalidos(List.of(new CampoInvalido(e.getPropertyName(), VALOR_INVALIDO))),
                headers, status, request);
    }

    private static ProblemDetail camposInvalidos(List<CampoInvalido> campos) {
        ProblemDetail corpo = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Confira os campos informados");
        corpo.setProperty("campos", campos);
        return corpo;
    }

    /** Em erro de conversão, a mensagem padrão traz nomes de classes Java: não serve para quem usa a API. */
    private static String mensagem(FieldError erro) {
        return erro.isBindingFailure() ? VALOR_INVALIDO : erro.getDefaultMessage();
    }

    public static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }
}
