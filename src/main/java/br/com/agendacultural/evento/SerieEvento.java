package br.com.agendacultural.evento;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Padrão de repetição ("toda quinta, 20h"). Cada ocorrência é um Evento
 * independente, então cancelar uma data não mexe nas outras.
 * A geração das ocorrências fica para o próximo PR.
 */
@Entity
@Table(name = "serie_evento")
public class SerieEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Frequencia frequencia;

    @Enumerated(EnumType.STRING)
    @Column(name = "dia_da_semana", nullable = false, length = 10)
    private DayOfWeek diaDaSemana;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "duracao_minutos", nullable = false)
    private int duracaoMinutos;

    @Column(name = "data_limite", nullable = false)
    private LocalDate dataLimite;

    protected SerieEvento() {
    }

    public Long getId() { return id; }
    public Frequencia getFrequencia() { return frequencia; }
    public DayOfWeek getDiaDaSemana() { return diaDaSemana; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public int getDuracaoMinutos() { return duracaoMinutos; }
    public LocalDate getDataLimite() { return dataLimite; }
}
