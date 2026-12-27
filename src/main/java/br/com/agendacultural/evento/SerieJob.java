package br.com.agendacultural.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Só decide QUANDO rodar: ao iniciar a aplicação e depois a cada intervalo. */
@Component
class SerieJob {

    private static final Logger log = LoggerFactory.getLogger(SerieJob.class);

    private final SerieService service;

    SerieJob(SerieService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${app.series.intervalo}")
    void executar() {
        int geradas = 0;
        for (Long id : service.idsACompletar()) {
            try {
                // Uma transação por série: um erro em uma não impede as outras.
                geradas += service.completar(id);
            } catch (RuntimeException e) {
                log.error("Não foi possível gerar as datas da série {}", id, e);
            }
        }
        if (geradas > 0) {
            log.info("Datas de séries geradas automaticamente: {}", geradas);
        }
    }
}
