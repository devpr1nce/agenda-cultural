package br.com.agendacultural.local;

import java.math.BigDecimal;
import java.util.List;

import br.com.agendacultural.evento.EventoResumo;
import br.com.agendacultural.evento.EventoService;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Locais ativos, para qualquer visitante. O dono do local não aparece. */
@RestController
@RequestMapping("/api/v1/locais")
public class LocalApiController {

    public record LocalResumo(String slug, String nome, String bairro, @Schema(nullable = true) String descricao) {
    }

    public record LocalDetalhe(
            String slug,
            String nome,
            String bairro,
            String endereco,
            @Schema(nullable = true) String descricao,
            @Schema(nullable = true) BigDecimal latitude,
            @Schema(nullable = true) BigDecimal longitude,
            @Schema(nullable = true) String telefone,
            @Schema(nullable = true) String instagram,
            @Schema(nullable = true) String site,
            List<EventoResumo> eventos) {
    }

    private final LocalService locais;
    private final EventoService eventos;

    public LocalApiController(LocalService locais, EventoService eventos) {
        this.locais = locais;
        this.eventos = eventos;
    }

    @GetMapping
    public List<LocalResumo> listar(@RequestParam(required = false) Long bairroId) {
        return locais.listarAtivos(bairroId).stream()
                .map(l -> new LocalResumo(l.getSlug(), l.getNome(), l.getBairro().getNome(), l.getDescricao())).toList();
    }

    @GetMapping("/{slug}")
    public LocalDetalhe detalhe(@PathVariable String slug) {
        Local l = locais.buscarPublicoPorSlug(slug);
        return new LocalDetalhe(l.getSlug(), l.getNome(), l.getBairro().getNome(), l.getEndereco(), l.getDescricao(),
                l.getLatitude(), l.getLongitude(), l.getTelefone(), l.getInstagram(), l.getSite(),
                eventos.proximosDoLocal(l.getId()).stream().map(EventoResumo::de).toList());
    }
}
