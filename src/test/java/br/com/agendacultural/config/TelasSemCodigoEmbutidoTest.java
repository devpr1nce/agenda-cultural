package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** A política de conteúdo (CSP) bloqueia em silêncio o que estiver embutido no HTML: o filtro só pararia de funcionar. */
class TelasSemCodigoEmbutidoTest {

    private static final Pattern EMBUTIDO = Pattern.compile("\\son[a-z]+=|\\sstyle=|<style|<script(?![^>]*src=)");

    @Test
    void scriptsEEstilosFicamEmArquivos() throws IOException {
        List<Path> telas;
        try (var arquivos = Files.walk(Path.of("src/main/resources/templates"))) {
            telas = arquivos.filter(p -> p.toString().endsWith(".html")).toList();
        }
        assertThat(telas).isNotEmpty().allSatisfy(tela ->
                assertThat(EMBUTIDO.matcher(Files.readString(tela)).results().map(r -> r.group().trim())).isEmpty());
    }
}
