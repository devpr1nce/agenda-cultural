package br.com.agendacultural.evento;

import static br.com.agendacultural.support.Fixtures.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import br.com.agendacultural.local.Local;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.support.Fixtures;
import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import org.junit.jupiter.api.Test;

/** Regras da série e das suas datas, sem Spring e sem banco. */
class SerieEventoTest {

    // AGORA é domingo, 20/12/2026.
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 20);
    private static final LocalDate QUINTA = LocalDate.of(2026, 12, 24);

    private final Usuario dono = Fixtures.usuario(1, Papel.ORGANIZADOR);
    private final Local local = Fixtures.local(10, dono);

    private SerieEvento serie(Frequencia frequencia, LocalDate limite) {
        return serie(frequencia, QUINTA.atTime(20, 0), Duration.ofHours(3), limite);
    }

    private SerieEvento serie(Frequencia frequencia, LocalDateTime inicio, Duration duracao, LocalDate limite) {
        Instant instante = inicio.toInstant(ZoneOffset.ofHours(-3));
        DadosEvento base = Fixtures.dados(local, instante, instante.plus(duracao), false, new BigDecimal("30"));
        return new SerieEvento(dono, base, frequencia, inicio, limite, AGORA);
    }

    private Evento ocorrencia(SerieEvento serie) {
        return new Evento(serie, QUINTA, "peca", serie.dadosPara(AGORA.plus(4, ChronoUnit.DAYS)));
    }

    @Test
    void semanalGeraOitoSemanasEContinuaDeOndeParou() {
        SerieEvento serie = serie(Frequencia.SEMANAL, LocalDate.of(2027, 12, 31));

        assertThat(serie.avancar(HOJE)).hasSize(8)
                .startsWith(QUINTA, LocalDate.of(2026, 12, 31))
                .endsWith(LocalDate.of(2027, 2, 11));
        assertThat(serie.avancar(HOJE)).isEmpty();
        assertThat(serie.avancar(HOJE.plusWeeks(1))).containsExactly(LocalDate.of(2027, 2, 18));
    }

    @Test
    void quinzenalContaAPartirDaPrimeiraData() {
        assertThat(serie(Frequencia.QUINZENAL, LocalDate.of(2027, 12, 31)).avancar(HOJE)).containsExactly(
                QUINTA, LocalDate.of(2027, 1, 7), LocalDate.of(2027, 1, 21), LocalDate.of(2027, 2, 4));
    }

    @Test
    void incluiADataLimiteENaoPassaDela() {
        SerieEvento serie = serie(Frequencia.SEMANAL, LocalDate.of(2027, 1, 7));

        assertThat(serie.avancar(HOJE)).hasSize(3).endsWith(LocalDate.of(2027, 1, 7));
        assertThat(serie.avancar(HOJE.plusYears(1))).isEmpty();
    }

    @Test
    void serieQueComecaLongeJaGeraAsPrimeirasDatas() {
        SerieEvento serie = serie(Frequencia.SEMANAL, LocalDateTime.of(2027, 6, 3, 20, 0),
                Duration.ofHours(3), LocalDate.of(2027, 12, 31));

        assertThat(serie.avancar(HOJE)).hasSize(8).startsWith(LocalDate.of(2027, 6, 3));
    }

    @Test
    void recusaSerieInvalida() {
        assertThatThrownBy(() -> serie(Frequencia.SEMANAL, null))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("até quando");
        assertThatThrownBy(() -> serie(Frequencia.QUINZENAL, QUINTA.plusDays(13)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("ao menos uma repetição");
        assertThatThrownBy(() -> serie(Frequencia.SEMANAL, QUINTA.atTime(20, 0), Duration.ofDays(7), QUINTA.plusYears(1)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("antes da próxima");
        assertThatThrownBy(() -> serie(Frequencia.SEMANAL, HOJE.atTime(8, 0), Duration.ofHours(1), QUINTA.plusYears(1)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("no futuro");
    }

    @Test
    void descreveARepeticaoEmPortugues() {
        assertThat(serie(Frequencia.SEMANAL, QUINTA.plusYears(1)).getRepeticao())
                .isEqualTo("Semanal, quinta-feira às 20:00");
    }

    @Test
    void dataSoEPublicadaDepoisDaSerie() {
        SerieEvento serie = serie(Frequencia.SEMANAL, QUINTA.plusYears(1));
        Evento evento = ocorrencia(serie);

        assertThatThrownBy(() -> evento.publicar(AGORA)).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Publique a série");
        serie.publicar();
        evento.publicar(AGORA);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.PUBLICADO);
    }

    @Test
    void naoPublicaSerieDeLocalDesativado() {
        SerieEvento serie = serie(Frequencia.SEMANAL, QUINTA.plusYears(1));
        local.desativar();
        assertThatThrownBy(serie::publicar).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void remarcarGuardaOPrimeiroInicioDivulgadoEADataPrevista() {
        SerieEvento serie = serie(Frequencia.SEMANAL, QUINTA.plusYears(1));
        Evento evento = ocorrencia(serie);
        Instant original = evento.getInicio();

        // Em rascunho ninguém viu a data, então não há o que avisar.
        evento.atualizar(serie.dadosPara(original.plus(1, ChronoUnit.HOURS)), AGORA);
        assertThat(evento.getRemarcadoDe()).isNull();
        evento.atualizar(serie.dadosPara(original), AGORA);

        serie.publicar();
        evento.publicar(AGORA);
        evento.atualizar(serie.dadosPara(original.plus(1, ChronoUnit.DAYS)), AGORA);
        evento.atualizar(serie.dadosPara(original.plus(2, ChronoUnit.DAYS)), AGORA);
        assertThat(evento.getRemarcadoDe()).isEqualTo(original);
        assertThat(evento.getDataPrevista()).isEqualTo(QUINTA);

        evento.atualizar(serie.dadosPara(original), AGORA);
        assertThat(evento.getRemarcadoDe()).isNull();
    }
}
