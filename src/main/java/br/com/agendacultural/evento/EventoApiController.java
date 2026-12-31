package br.com.agendacultural.evento;

import br.com.agendacultural.shared.PaginaResposta;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Eventos para qualquer visitante, com os mesmos filtros da agenda. */
@RestController
@RequestMapping("/api/v1")
public class EventoApiController {

    private final EventoService eventos;
    private final VitrineService vitrine;

    public EventoApiController(EventoService eventos, VitrineService vitrine) {
        this.eventos = eventos;
        this.vitrine = vitrine;
    }

    @GetMapping("/vitrine")
    public Vitrine vitrine() {
        return vitrine.montar();
    }

    @GetMapping("/eventos")
    public PaginaResposta<EventoResumo> buscar(@Valid @ParameterObject @ModelAttribute EventoFiltro filtro) {
        return PaginaResposta.de(eventos.buscarAgenda(filtro), EventoResumo::de);
    }

    @GetMapping("/eventos/{slug}")
    public EventoDetalhe detalhe(@PathVariable String slug) {
        return EventoDetalhe.de(eventos.buscarPublicoPorSlug(slug));
    }
}
