package br.com.agendacultural.evento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.agendacultural.catalogo.CategoriaRepository;
import br.com.agendacultural.evento.Vitrine.Fileira;
import br.com.agendacultural.evento.Vitrine.FiltroDaFileira;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Escolhe o que aparece na página inicial. Cancelados ficam só na agenda e na página do evento. */
@Service
@Transactional(readOnly = true)
public class VitrineService {

    private static final int DESTAQUES = 6;
    private static final int DESTAQUES_POR_CATEGORIA = 2;
    /** De quantos eventos os destaques saem. Folga para as regras de variedade descartarem repetidos. */
    private static final int CANDIDATOS = 100;
    private static final int EVENTOS_POR_FILEIRA = 12;
    /** Com menos que isto, a fileira fica vazia demais e não aparece. */
    private static final int MINIMO_POR_FILEIRA = 3;

    private final EventoService eventos;
    private final CategoriaRepository categorias;

    public VitrineService(EventoService eventos, CategoriaRepository categorias) {
        this.eventos = eventos;
        this.categorias = categorias;
    }

    public Vitrine montar() {
        List<Fileira> fileiras = new ArrayList<>();
        adicionar(fileiras, "Hoje", new FiltroDaFileira(Periodo.HOJE, null, null));
        adicionar(fileiras, "Neste fim de semana", new FiltroDaFileira(Periodo.FIM_DE_SEMANA, null, null));
        adicionar(fileiras, "Entrada gratuita", new FiltroDaFileira(null, true, null));
        categorias.findAllByOrderByNomeAsc().forEach(c ->
                adicionar(fileiras, c.getNome(), new FiltroDaFileira(null, null, c.getId())));
        return new Vitrine(destaques(), fileiras);
    }

    /** Os próximos com imagem, variando: até 2 por categoria e uma data por série. */
    private List<EventoResumo> destaques() {
        Map<Long, Integer> porCategoria = new HashMap<>();
        Set<Long> series = new HashSet<>();
        return eventos.publicadosComImagem(CANDIDATOS).stream()
                // Ler só o id da série não faz outra consulta.
                .filter(e -> e.getSerie() == null || series.add(e.getSerie().getId()))
                .filter(e -> porCategoria.merge(e.getCategoria().getId(), 1, Integer::sum) <= DESTAQUES_POR_CATEGORIA)
                .limit(DESTAQUES)
                .map(EventoResumo::de)
                .toList();
    }

    private void adicionar(List<Fileira> fileiras, String titulo, FiltroDaFileira filtro) {
        EventoFiltro busca = new EventoFiltro();
        busca.setPeriodo(filtro.periodo());
        busca.setGratuito(Boolean.TRUE.equals(filtro.gratuito()));
        busca.setCategoriaId(filtro.categoriaId());
        List<EventoResumo> encontrados = eventos.publicados(busca, EVENTOS_POR_FILEIRA).stream()
                .map(EventoResumo::de).toList();
        if (encontrados.size() >= MINIMO_POR_FILEIRA) {
            fileiras.add(new Fileira(titulo, filtro, encontrados));
        }
    }
}
