package br.com.agendacultural.catalogo;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Opções dos filtros. */
@RestController
@RequestMapping("/api/v1")
public class CatalogoApiController {

    public record CategoriaResposta(Long id, String nome, String slug) {
        public static CategoriaResposta de(Categoria c) {
            return new CategoriaResposta(c.getId(), c.getNome(), c.getSlug());
        }
    }

    public record BairroResposta(Long id, String nome) {
    }

    private final CategoriaRepository categorias;
    private final BairroService bairros;

    public CatalogoApiController(CategoriaRepository categorias, BairroService bairros) {
        this.categorias = categorias;
        this.bairros = bairros;
    }

    @GetMapping("/categorias")
    public List<CategoriaResposta> categorias() {
        return categorias.findAllByOrderByNomeAsc().stream().map(CategoriaResposta::de).toList();
    }

    @GetMapping("/bairros")
    public List<BairroResposta> bairros() {
        return bairros.daCidadeAtual().stream().map(b -> new BairroResposta(b.getId(), b.getNome())).toList();
    }
}
