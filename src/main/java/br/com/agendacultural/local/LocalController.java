package br.com.agendacultural.local;

import br.com.agendacultural.catalogo.BairroRepository;
import br.com.agendacultural.evento.EventoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Páginas públicas de locais. */
@Controller
@RequestMapping("/locais")
public class LocalController {

    private final LocalService service;
    private final EventoService eventoService;
    private final BairroRepository bairros;

    public LocalController(LocalService service, EventoService eventoService, BairroRepository bairros) {
        this.service = service;
        this.eventoService = eventoService;
        this.bairros = bairros;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Long bairroId, Model model) {
        model.addAttribute("locais", service.listarAtivos(bairroId));
        model.addAttribute("bairros", bairros.findAllByOrderByNomeAsc());
        model.addAttribute("bairroId", bairroId);
        return "locais/lista";
    }

    @GetMapping("/{slug}")
    public String detalhe(@PathVariable String slug, Model model) {
        Local local = service.buscarPublicoPorSlug(slug);
        model.addAttribute("local", local);
        model.addAttribute("eventos", eventoService.proximosDoLocal(local.getId()));
        return "locais/detalhe";
    }
}
