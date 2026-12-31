package br.com.agendacultural.catalogo;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Lê os bairros do Censo 2022 na API pública do SIDRA (tabela 9923). Não exige chave. */
@Component
public class IbgeClient {

    // n102 = bairro, n6 = município, v/93 = população residente, h/n = sem linha de cabeçalho
    private static final String BAIRROS_DO_MUNICIPIO = "/values/t/9923/n102/in n6 {codigo}/v/93/p/2022/h/n";

    private final RestClient http;

    public IbgeClient(RestClient.Builder builder, @Value("${app.ibge.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    /** Lista vazia: o município existe, mas não tem bairros no IBGE (ex.: São Paulo). */
    public List<BairroIbge> buscarBairros(int codigoCidade) {
        List<Linha> linhas = http.get()
                .uri(BAIRROS_DO_MUNICIPIO, codigoCidade)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return linhas == null
                ? List.of()
                : linhas.stream().map(l -> BairroIbge.de(l.codigo(), l.nome())).toList();
    }

    /** D1C e D1N são os nomes que o SIDRA dá ao código e ao nome do bairro. */
    private record Linha(@JsonProperty("D1C") long codigo, @JsonProperty("D1N") String nome) {
    }
}
