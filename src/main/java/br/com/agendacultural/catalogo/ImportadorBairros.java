package br.com.agendacultural.catalogo;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Ao iniciar, importa do IBGE os bairros das cidades em app.ibge.importar.
 * Vazio por padrão: no dia a dia a aplicação não depende do IBGE.
 */
@Component
@Order(1) // antes do EventosDemoDev, que precisa dos bairros da cidade
public class ImportadorBairros implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImportadorBairros.class);

    private final IbgeClient ibge;
    private final BairroService service;
    private final List<Integer> cidades;

    public ImportadorBairros(IbgeClient ibge, BairroService service,
                             @Value("${app.ibge.importar}") List<Integer> cidades) {
        this.ibge = ibge;
        this.service = service;
        this.cidades = cidades;
    }

    @Override
    public void run(ApplicationArguments args) {
        cidades.forEach(this::importar);
    }

    private void importar(int codigoCidade) {
        try {
            List<BairroIbge> bairros = ibge.buscarBairros(codigoCidade);
            if (bairros.isEmpty()) {
                log.warn("O IBGE não tem bairros para o município {}", codigoCidade);
                return;
            }
            int criados = service.sincronizar(codigoCidade, bairros);
            log.info("Bairros de {}/{}: {} no IBGE, {} novos",
                    bairros.getFirst().cidade(), bairros.getFirst().uf(), bairros.size(), criados);
        } catch (RuntimeException e) {
            // IBGE fora do ar ou código errado não pode derrubar o site nem impedir as outras cidades.
            log.error("Falha ao importar os bairros do município {}", codigoCidade, e);
        }
    }
}
