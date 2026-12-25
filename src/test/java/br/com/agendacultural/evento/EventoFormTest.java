package br.com.agendacultural.evento;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Validação da URL da capa: sem Spring e sem banco. */
class EventoFormTest {

    private static final Path CAPAS = Path.of("src/main/resources/static/img/eventos");

    private static ValidatorFactory fabrica;
    private static Validator validator;

    @BeforeAll
    static void criarValidator() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validator = fabrica.getValidator();
    }

    @AfterAll
    static void fecharFabrica() {
        fabrica.close();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "http://exemplo.com/capa.jpg",
            "https://exemplo.com/fotos/capa.png?largura=800&v=2#topo",
            "https://exemplo.com/capa%20%28final%29.jpg"
    })
    void aceitaUrlNormalOuVazia(String url) {
        assertThat(mensagensDaCapa(url)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("capasDoProjeto")
    void aceitaCapasDoProjeto(String url) {
        assertThat(mensagensDaCapa(url)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://exemplo.com/a.jpg');position:fixed;inset:0;background:url('x",
            "https://exemplo.com/a'b.jpg",
            "https://exemplo.com/a\"b.jpg",
            "https://exemplo.com/a(b.jpg",
            "https://exemplo.com/a)b.jpg",
            "https://exemplo.com/a b.jpg",
            "https://exemplo.com/a\nb.jpg",
            "https://exemplo.com/a\\27b.jpg",
            "/img/a');position:fixed;inset:0;background:url('x",
            "/img/a'b.svg",
            "/img/a\"b.svg",
            "/img/a(b.svg",
            "/img/a)b.svg",
            "/img/a b.svg",
            "/img/a\\27b.svg"
    })
    void recusaCaracteresQueQuebramOCss(String url) {
        assertThat(mensagensDaCapa(url)).singleElement().asString().contains("sem aspas, parênteses");
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert", "data:image/png;base64,AAAA", "/css/app.css", "https://", "/img/"})
    void recusaOutrosEnderecos(String url) {
        assertThat(mensagensDaCapa(url)).hasSize(1);
    }

    private static Stream<String> capasDoProjeto() throws IOException {
        try (var arquivos = Files.list(CAPAS)) {
            return arquivos.map(a -> "/img/eventos/" + a.getFileName()).sorted().toList().stream();
        }
    }

    private static Stream<String> mensagensDaCapa(String url) {
        var form = new EventoForm();
        form.setImagemCapaUrl(url);
        return validator.validateProperty(form, "imagemCapaUrl").stream().map(v -> v.getMessage());
    }
}
