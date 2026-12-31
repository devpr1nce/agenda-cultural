package br.com.agendacultural.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Entrega o front-end, que o Dockerfile compila e coloca em react/index.html e static/assets.
 * Pela IDE ou pelo Maven ele não é compilado: use o Vite, que repassa o resto para cá.
 */
@Configuration
public class PaginaReact implements WebMvcConfigurer {

    private static final String SEM_FRONT_END = """
            <!DOCTYPE html><html lang="pt-BR"><meta charset="UTF-8"><title>Agenda Cultural</title>
            <p>Esta página é do front-end, que não foi compilado aqui. Em desenvolvimento, rode "npm run dev" na pasta
            frontend e abra <a href="http://localhost:5173/eventos">localhost:5173</a>.</p></html>""";

    /** Cada compilação gera nomes novos para os arquivos, então o navegador pode guardá-los por um ano. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        registro.addResourceHandler("/assets/**").addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());
    }

    public ResponseEntity<String> abrir() throws IOException {
        var pagina = new ClassPathResource("react/index.html");
        var resposta = ResponseEntity.status(pagina.exists() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8));
        return resposta.body(pagina.exists() ? pagina.getContentAsString(StandardCharsets.UTF_8) : SEM_FRONT_END);
    }
}
