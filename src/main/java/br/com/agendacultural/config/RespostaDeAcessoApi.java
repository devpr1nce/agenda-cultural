package br.com.agendacultural.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import br.com.agendacultural.shared.ErrosApi;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Na API, falta de login ou de permissão é uma resposta em JSON. Redirecionar para /login só serve às páginas. */
@Component
public class RespostaDeAcessoApi implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;

    public RespostaDeAcessoApi(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        responder(response, HttpStatus.UNAUTHORIZED, "Login necessário", "Entre na sua conta para continuar");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        responder(response, HttpStatus.FORBIDDEN, "Sem permissão", "Você não tem permissão para fazer isso");
    }

    public void sessaoEncerrada(HttpServletResponse response) throws IOException {
        responder(response, HttpStatus.UNAUTHORIZED, "Sessão encerrada",
                "Sua sessão foi encerrada porque os dados da conta mudaram. Entre de novo");
    }

    private void responder(HttpServletResponse response, HttpStatus status, String titulo, String detalhe)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(response.getWriter(), ErrosApi.problema(status, titulo, detalhe));
    }
}
