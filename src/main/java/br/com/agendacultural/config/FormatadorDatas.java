package br.com.agendacultural.config;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Converte entre UTC (banco) e o fuso da cidade (tela).
 * Os cards e as datas curtas são formatados no front-end, em util/formatos.ts.
 * Nas telas: ${@formatadorDatas.formatar(evento.inicio)}
 */
@Component
public class FormatadorDatas {

    private static final DateTimeFormatter EXIBICAO =
            DateTimeFormatter.ofPattern("EEE, dd/MM/yyyy 'às' HH:mm", Locale.of("pt", "BR"));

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
