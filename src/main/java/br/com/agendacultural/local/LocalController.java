package br.com.agendacultural.local;

import java.io.IOException;

import br.com.agendacultural.config.PaginaReact;
import br.com.agendacultural.config.PaginaReact.Cabeca;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/** Páginas públicas de locais, em React. Daqui sai só a prévia de cada link; os dados vêm de /api/v1. */
@Controller
@RequestMapping("/locais")
public class LocalController {

    private final LocalService service;
    private final PaginaReact react;
    private final String onde;

    public LocalController(LocalService service, PaginaReact react, @Value("${app.onde}") String onde) {
        this.service = service;
        this.react = react;
        this.onde = onde;
    }

    @GetMapping
    public ResponseEntity<String> listar() throws IOException {
        return react.abrir(new Cabeca("Locais",
                "Bares, teatros, galerias e casas de show " + onde + ", com os próximos eventos de cada um.", null));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<String> detalhe(@PathVariable String slug) throws IOException {
        Local l = service.buscarPublicoPorSlug(slug);
        return react.abrir(new Cabeca(l.getNome(), "%s, %s. %s".formatted(l.getEndereco(), l.getBairro().getNome(),
                l.getDescricao() == null ? "" : l.getDescricao()), null));
    }
}
