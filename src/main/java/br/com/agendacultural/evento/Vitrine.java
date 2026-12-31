package br.com.agendacultural.evento;

import java.util.List;

/** A página inicial inteira, em uma só chamada. */
public record Vitrine(List<EventoResumo> destaques, List<Fileira> fileiras) {

    /** Um dos campos do filtro vem preenchido: é o que o "ver todos" da fileira usa em /eventos. */
    public record Fileira(String titulo, FiltroDaFileira filtro, List<EventoResumo> eventos) {
    }

    public record FiltroDaFileira(Periodo periodo, Boolean gratuito, Long categoriaId) {
    }
}
