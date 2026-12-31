package br.com.agendacultural.evento;

import java.io.IOException;

import br.com.agendacultural.config.FormatadorDatas;
import br.com.agendacultural.config.PaginaReact;
import br.com.agendacultural.config.PaginaReact.Cabeca;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/** Páginas públicas, em React. Daqui sai só a prévia de cada link; os dados vêm de /api/v1. */
@Controller
@RequestMapping("/eventos")
public class EventoController {

    private final EventoService service;
    private final FormatadorDatas datas;
    private final PaginaReact react;
    private final String onde;

    public EventoController(EventoService service, FormatadorDatas datas, PaginaReact react,
                            @Value("${app.onde}") String onde) {
        this.service = service;
        this.datas = datas;
        this.react = react;
        this.onde = onde;
    }

    @GetMapping
    public ResponseEntity<String> agenda() throws IOException {
        return react.abrir(new Cabeca("O que fazer " + onde,
                "Shows, teatro, festas, exposições e feiras " + onde + ". Busque por data, bairro ou preço.", null));
    }

    /** Evento que não existe ou não está visível responde 404, e não uma página vazia. */
    @GetMapping("/{slug}")
    public ResponseEntity<String> detalhe(@PathVariable String slug) throws IOException {
        Evento e = service.buscarPublicoPorSlug(slug);
        String situacao = switch (e.getStatus()) {
            case CANCELADO -> "Evento cancelado. ";
            case ENCERRADO -> "Este evento já aconteceu. ";
            default -> "";
        };
        String descricao = e.getDescricao() == null ? "" : e.getDescricao();
        return react.abrir(new Cabeca(e.getTitulo(), "%s%s, %s, %s. %s".formatted(situacao, datas.formatar(e.getInicio()),
                e.getLocal().getNome(), e.getLocal().getBairro().getNome(), descricao), e.getImagemCapaUrl()));
    }
}
