package br.com.agendacultural.catalogo;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class ImportadorBairrosTest {

    private static final List<BairroIbge> RECIFE = List.of(new BairroIbge(2611606001L, "Recife", "Recife", "PE"));

    private final IbgeClient ibge = mock(IbgeClient.class);
    private final BairroService service = mock(BairroService.class);

    @Test
    void semCidadesNaoChamaOIbge() {
        new ImportadorBairros(ibge, service, List.of()).run(null);
        verifyNoInteractions(ibge, service);
    }

    @Test
    void falhaEmUmaCidadeNaoImpedeASeguinte() {
        when(ibge.buscarBairros(2800308)).thenThrow(new ResourceAccessException("fora do ar"));
        when(ibge.buscarBairros(2611606)).thenReturn(RECIFE);

        assertThatCode(() -> new ImportadorBairros(ibge, service, List.of(2800308, 2611606)).run(null))
                .doesNotThrowAnyException();
        verify(service).sincronizar(2611606, RECIFE);
    }

    @Test
    void cidadeSemBairrosNaoGravaNada() {
        when(ibge.buscarBairros(3550308)).thenReturn(List.of());
        new ImportadorBairros(ibge, service, List.of(3550308)).run(null);
        verify(service, never()).sincronizar(anyInt(), any());
    }
}
