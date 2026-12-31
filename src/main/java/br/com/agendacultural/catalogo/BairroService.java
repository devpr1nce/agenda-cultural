package br.com.agendacultural.catalogo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BairroService {

    private final BairroRepository bairros;
    private final CidadeRepository cidades;
    private final int cidadeAtual;

    public BairroService(BairroRepository bairros, CidadeRepository cidades,
                         @Value("${app.cidade-ibge}") int cidadeAtual) {
        this.bairros = bairros;
        this.cidades = cidades;
        this.cidadeAtual = cidadeAtual;
    }

    /** Só a cidade configurada: misturar cidades mostraria vários "Centro" sem como diferenciar. */
    public List<Bairro> daCidadeAtual() {
        return bairros.findByCidadeCodigoIbgeOrderByNomeAsc(cidadeAtual);
    }

    /**
     * Cria os bairros que faltam e corrige os nomes que mudaram. Repetir não duplica.
     * Nunca apaga: um bairro que saiu do IBGE pode ter locais cadastrados.
     *
     * @return quantos bairros foram criados
     */
    @Transactional
    public int sincronizar(int codigoCidade, List<BairroIbge> doIbge) {
        if (doIbge.isEmpty()) {
            return 0;
        }
        BairroIbge primeiro = doIbge.getFirst();
        Cidade cidade = cidades.findByCodigoIbge(codigoCidade)
                .orElseGet(() -> cidades.save(new Cidade(codigoCidade, primeiro.cidade(), primeiro.uf())));

        Map<Long, Bairro> porCodigo = new HashMap<>();
        Map<String, Bairro> semCodigo = new HashMap<>();
        for (Bairro b : bairros.findByCidadeCodigoIbgeOrderByNomeAsc(codigoCidade)) {
            if (b.getCodigoIbge() != null) {
                porCodigo.put(b.getCodigoIbge(), b);
            } else {
                semCodigo.put(b.getNome().toLowerCase(), b);
            }
        }

        int criados = 0;
        for (BairroIbge novo : doIbge) {
            Bairro existente = porCodigo.get(novo.codigo());
            if (existente == null) {
                // Cadastrado à mão antes da importação: aproveita o registro em vez de duplicar.
                existente = semCodigo.remove(novo.nome().toLowerCase());
            }
            if (existente != null) {
                existente.atualizarPeloIbge(novo.codigo(), novo.nome());
            } else {
                bairros.save(new Bairro(cidade, novo.codigo(), novo.nome()));
                criados++;
            }
        }
        return criados;
    }
}
