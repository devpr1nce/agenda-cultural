package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * No celular cada linha vira um cartão e o cabeçalho some. O nome da coluna passa a vir do data-rotulo:
 * sem ele, ou com o texto errado, o cartão mostra um valor sem dizer o que é.
 */
class TabelasNoCelularTest {

    private static final Pattern TABELA = Pattern.compile("<table class=\"tabela\".*?</table>", Pattern.DOTALL);
    private static final Pattern COLUNA = Pattern.compile("<th>(.*?)</th>");
    private static final Pattern CELULA = Pattern.compile("<td(?: [^>]*?data-rotulo=\"(.*?)\")?");

    @Test
    void cadaCelulaTemONomeDaSuaColuna() throws IOException {
        List<String> tabelas = new ArrayList<>();
        try (var arquivos = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path tela : arquivos.filter(p -> p.toString().endsWith(".html")).toList()) {
                TABELA.matcher(Files.readString(tela)).results().map(MatchResult::group).forEach(tabelas::add);
            }
        }
        assertThat(tabelas).isNotEmpty().allSatisfy(tabela ->
                assertThat(textos(CELULA, tabela)).isEqualTo(textos(COLUNA, tabela)));
    }

    private static List<String> textos(Pattern padrao, String tabela) {
        return padrao.matcher(tabela).results().map(r -> String.valueOf(r.group(1))).toList();
    }
}
