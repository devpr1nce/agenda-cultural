package br.com.agendacultural.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

class SlugUtilTest {

    @Test
    void removeAcentosEspacosESimbolos() {
        assertThat(SlugUtil.gerar("Forró do Bar X!  Ao Vivo")).isEqualTo("forro-do-bar-x-ao-vivo");
    }

    @Test
    void textoSemLetrasViraItem() {
        assertThat(SlugUtil.gerar("!!!")).isEqualTo("item");
    }

    @Test
    void acrescentaSufixoQuandoJaExiste() {
        Set<String> existentes = Set.of("show", "show-2");
        assertThat(SlugUtil.unico("show", existentes::contains)).isEqualTo("show-3");
        assertThat(SlugUtil.unico("novo", existentes::contains)).isEqualTo("novo");
    }
}
