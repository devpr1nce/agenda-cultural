package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class FormatadorDatasTest {

    private final FormatadorDatas datas = new FormatadorDatas("America/Sao_Paulo");

    @Test
    void usaODiaDoFusoDaCidadeENaoODeUtc() {
        // 01:00 UTC de domingo ainda é sábado à noite em São Paulo
        assertThat(datas.formatar(Instant.parse("2026-12-27T01:00:00Z"))).isEqualTo("sáb., 26/12/2026 às 22:00");
    }
}
