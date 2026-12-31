package br.com.agendacultural.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BairroIbgeTest {

    @Test
    void separaBairroCidadeEUf() {
        assertThat(BairroIbge.de(2704302034L, "Poço - Maceió - AL"))
                .isEqualTo(new BairroIbge(2704302034L, "Poço", "Maceió", "AL"));
    }

    @Test
    void mantemHifenDoNomeDoBairro() {
        assertThat(BairroIbge.de(1L, "Km - 32 - Nova Iguaçu - RJ").nome()).isEqualTo("Km - 32");
    }

    @Test
    void recusaNomeForaDoPadrao() {
        assertThatThrownBy(() -> BairroIbge.de(1L, "Poço")).isInstanceOf(IllegalArgumentException.class);
    }
}
