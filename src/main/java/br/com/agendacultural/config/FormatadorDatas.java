package br.com.agendacultural.config;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Converte entre UTC (banco) e o fuso da cidade (tela).
 * Nas telas: ${@formatadorDatas.formatar(evento.inicio)}
 */
@Component
public class FormatadorDatas {

    private static final DateTimeFormatter EXIBICAO =
            DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy 'às' HH:mm", Locale.of("pt", "BR"));

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM", PT_BR);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", PT_BR);

    private final ZoneId zona;

    public FormatadorDatas(@Value("${app.zona}") String zona) {
        this.zona = ZoneId.of(zona);
    }

    public ZoneId zona() {
        return zona;
    }

    public String formatar(Instant instante) {
        return instante == null ? "" : EXIBICAO.format(instante.atZone(zona));
    }

    /** Dia do mês, para o destaque do card: "27". */
    public String dia(Instant instante) {
        return String.valueOf(instante.atZone(zona).getDayOfMonth());
    }

    /** Mês abreviado e sem ponto: "dez". */
    public String mes(Instant instante) {
        return instante.atZone(zona).getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
    }

    /** Dia da semana abreviado e sem ponto: "sáb". */
    public String diaDaSemana(Instant instante) {
        return instante.atZone(zona).getDayOfWeek().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
    }

    /** "20:00 às 23:00" ou, se durar mais de um dia (ex.: exposição), "em cartaz até 17/01". */
    public String horario(Instant inicio, Instant fim) {
        if (Duration.between(inicio, fim).toHours() >= 24) {
            return "em cartaz até " + DIA_MES.format(fim.atZone(zona));
        }
        return HORA.format(inicio.atZone(zona)) + " às " + HORA.format(fim.atZone(zona));
    }

    public Instant paraInstante(LocalDateTime dataHoraLocal) {
        return dataHoraLocal == null ? null : dataHoraLocal.atZone(zona).toInstant();
    }

    public LocalDateTime paraLocal(Instant instante) {
        return instante == null ? null : LocalDateTime.ofInstant(instante, zona);
    }

    public LocalDate hoje() {
        return LocalDate.now(zona);
    }

    public Instant inicioDoDia(LocalDate data) {
        return data.atStartOfDay(zona).toInstant();
    }
}
