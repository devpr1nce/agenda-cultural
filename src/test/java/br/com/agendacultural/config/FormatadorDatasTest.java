package br.com.agendacultural.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class FormatadorDatasTest {

    private final FormatadorDatas datas = new FormatadorDatas("America/Sao_Paulo");

    @Test
    void dataDoCardUsaOFusoDaCidade() {
        // 01:00 UTC de domingo ainda é sábado à noite em São Paulo
        Instant inicio = Instant.parse("2026-12-27T01:00:00Z");
        assertThat(datas.diaDaSemana(inicio)).isEqualTo("sáb");
        assertThat(datas.dia(inicio)).isEqualTo("26");
        assertThat(datas.mes(inicio)).isEqualTo("dez");
    }

    @Test
    void eventoQueViraANoiteMostraHorario() {
        assertThat(datas.horario(Instant.parse("2026-12-27T01:00:00Z"), Instant.parse("2026-12-27T07:00:00Z")))
                .isEqualTo("22:00 às 04:00");
    }

    @Test
    void eventoDeVariosDiasMostraAteQuando() {
        assertThat(datas.horario(Instant.parse("2026-12-27T13:00:00Z"), Instant.parse("2027-01-17T13:00:00Z")))
                .isEqualTo("em cartaz até 17/01");
    }
}
