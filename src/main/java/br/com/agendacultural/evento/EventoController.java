package br.com.agendacultural.evento;

import br.com.agendacultural.catalogo.BairroRepository;
import br.com.agendacultural.catalogo.CategoriaRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/** Páginas públicas: qualquer visitante acessa. */
@Controller
@RequestMapping("/eventos")
public class EventoController {

    private final EventoService service;
    private final CategoriaRepository categorias;
    private final BairroRepository bairros;

    public EventoController(EventoService service, CategoriaRepository categorias, BairroRepository bairros) {
        this.service = service;
        this.categorias = categorias;
        this.bairros = bairros;
    }

    @GetMapping
    public String agenda(@Valid @ModelAttribute("filtro") EventoFiltro filtro, Model model) {
        model.addAttribute("pagina", service.buscarAgenda(filtro));
        model.addAttribute("periodos", Periodo.values());
        model.addAttribute("categorias", categorias.findAllByOrderByNomeAsc());
        model.addAttribute("bairros", bairros.findAllByOrderByNomeAsc());
        return "eventos/lista";
    }

    @GetMapping("/{slug}")
    public String detalhe(@PathVariable String slug, Model model) {
        model.addAttribute("evento", service.buscarPublicoPorSlug(slug));
        return "eventos/detalhe";
    }
}
