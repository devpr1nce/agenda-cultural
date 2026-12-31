package br.com.agendacultural.shared;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Lista paginada da API. A primeira página é a 0. */
public record PaginaResposta<T>(List<T> itens, int pagina, int totalPaginas, long totalItens) {

    public static <E, T> PaginaResposta<T> de(Page<E> pagina, Function<E, T> converter) {
        return new PaginaResposta<>(pagina.getContent().stream().map(converter).toList(),
                pagina.getNumber(), pagina.getTotalPages(), pagina.getTotalElements());
    }
}
