package br.com.agendacultural.catalogo;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Um bairro como o IBGE devolve, já com o nome separado da cidade e da UF. */
public record BairroIbge(long codigo, String nome, String cidade, String uf) {

    // O primeiro grupo é guloso porque o nome do bairro pode ter hífen: "Km - 32 - Nova Iguaçu - RJ".
    private static final Pattern NOME_COMPLETO = Pattern.compile("^(.+) - (.+) - ([A-Z]{2})$");

    static BairroIbge de(long codigo, String nomeCompleto) {
        Matcher m = NOME_COMPLETO.matcher(nomeCompleto);
        if (!m.matches()) {
            throw new IllegalArgumentException("Nome de bairro fora do padrão do IBGE: " + nomeCompleto);
        }
        return new BairroIbge(codigo, m.group(1), m.group(2), m.group(3));
    }
}
