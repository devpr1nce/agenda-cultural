package br.com.agendacultural.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.HtmlUtils;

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

    private static final String TITULO_ORIGINAL = "<title>Agenda Cultural</title>";
    private static final String PREVIA_PADRAO = "/img/previa/agenda-cultural.png";
    private static final Pattern ILUSTRACAO = Pattern.compile("/img/eventos/([\\w-]+)\\.svg");
    private static final int TAMANHO_DA_DESCRICAO = 200;

    /** O que aparece quando o link é compartilhado. A imagem é a capa do evento, ou nula para usar a do site. */
    public record Cabeca(String titulo, String descricao, String imagem) {
    }

    /** Cada compilação gera nomes novos para os arquivos, então o navegador pode guardá-los por um ano. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        registro.addResourceHandler("/assets/**").addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());
    }

    /** WhatsApp e buscadores leem o cabeçalho sem executar o React, por isso ele já sai preenchido. */
    public ResponseEntity<String> abrir(Cabeca cabeca) throws IOException {
        var pagina = new ClassPathResource("react/index.html");
        var resposta = ResponseEntity.status(pagina.exists() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8));
        return resposta.body(pagina.exists()
                ? pagina.getContentAsString(StandardCharsets.UTF_8).replace(TITULO_ORIGINAL, etiquetas(cabeca))
                : SEM_FRONT_END);
    }

    private static String etiquetas(Cabeca cabeca) {
        String site = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        String endereco = ServletUriComponentsBuilder.fromCurrentRequestUri().toUriString();
        String imagem = previa(cabeca.imagem());
        return """
                <title>%1$s · Agenda Cultural</title>
                    <meta name="description" content="%2$s" />
                    <link rel="canonical" href="%3$s" />
                    <meta property="og:type" content="website" />
                    <meta property="og:site_name" content="Agenda Cultural" />
                    <meta property="og:locale" content="pt_BR" />
                    <meta property="og:title" content="%1$s" />
                    <meta property="og:description" content="%2$s" />
                    <meta property="og:url" content="%3$s" />
                    <meta property="og:image" content="%4$s" />
                    <meta name="twitter:card" content="summary_large_image" />""".formatted(
                escapar(cabeca.titulo()), escapar(resumir(cabeca.descricao())), escapar(endereco),
                escapar(imagem.startsWith("/") ? site + imagem : imagem));
    }

    /** O WhatsApp não mostra SVG: cada ilustração do projeto tem uma cópia em PNG (veja frontend/scripts/previas.mjs). */
    private static String previa(String capa) {
        if (capa == null || capa.isBlank()) {
            return PREVIA_PADRAO;
        }
        Matcher ilustracao = ILUSTRACAO.matcher(capa);
        if (ilustracao.matches()) {
            String png = "/img/previa/" + ilustracao.group(1) + ".png";
            return new ClassPathResource("static" + png).exists() ? png : PREVIA_PADRAO;
        }
        return capa.toLowerCase().endsWith(".svg") ? PREVIA_PADRAO : capa;
    }

    /** Em uma linha só e sem cortar palavra no meio. */
    private static String resumir(String texto) {
        String linha = texto.strip().replaceAll("\\s+", " ");
        if (linha.length() <= TAMANHO_DA_DESCRICAO) {
            return linha;
        }
        int corte = linha.lastIndexOf(' ', TAMANHO_DA_DESCRICAO);
        return linha.substring(0, corte > 0 ? corte : TAMANHO_DA_DESCRICAO) + "…";
    }

    /** Os textos vêm dos organizadores: sem isto, um título poderia injetar HTML na página. */
    private static String escapar(String texto) {
        return HtmlUtils.htmlEscape(texto, StandardCharsets.UTF_8.name());
    }
}
