package br.com.agendacultural.evento;

import java.io.IOException;

import br.com.agendacultural.config.PaginaReact;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/** Páginas públicas: qualquer visitante acessa. */
@Controller
@RequestMapping("/eventos")
public class EventoController {

    private final EventoService service;
    private final PaginaReact react;

    public EventoController(EventoService service, PaginaReact react) {
        this.service = service;
        this.react = react;
    }

    /** Página inicial, em React. Os dados vêm de /api/v1. */
    @GetMapping
    public ResponseEntity<String> agenda() throws IOException {
        return react.abrir();
    }

    @GetMapping("/{slug}")
    public String detalhe(@PathVariable String slug, Model model) {
        model.addAttribute("evento", service.buscarPublicoPorSlug(slug));
        return "eventos/detalhe";
    }
}
