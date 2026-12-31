package br.com.agendacultural.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Respostas copiadas da API real. O teste não acessa a internet. */
class IbgeClientTest {

    private static final String URL = "https://ibge.teste/values/t/9923/n102/in%20n6%202704302/v/93/p/2022/h/n";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final IbgeClient client = new IbgeClient(builder, "https://ibge.teste");

    @Test
    void leOsBairrosDoMunicipio() {
        servidor.expect(requestTo(URL)).andRespond(withSuccess("""
                [{"NC":"102","NN":"Bairro","V":"25454","D1C":"2704302001","D1N":"Antares - Maceió - AL","D3N":"2022"},
                 {"NC":"102","NN":"Bairro","V":"14389","D1C":"2704302002","D1N":"Barro Duro - Maceió - AL","D3N":"2022"}]
                """, MediaType.APPLICATION_JSON));

        assertThat(client.buscarBairros(2704302)).containsExactly(
                new BairroIbge(2704302001L, "Antares", "Maceió", "AL"),
                new BairroIbge(2704302002L, "Barro Duro", "Maceió", "AL"));
        servidor.verify();
    }

    @Test
    void municipioSemBairrosDevolveListaVazia() {
        servidor.expect(requestTo(URL)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        assertThat(client.buscarBairros(2704302)).isEmpty();
    }

    @Test
    void codigoInvalidoViraErro() {
        servidor.expect(requestTo(URL)).andRespond(withBadRequest());
        assertThatThrownBy(() -> client.buscarBairros(2704302)).isInstanceOf(RestClientException.class);
    }
}
