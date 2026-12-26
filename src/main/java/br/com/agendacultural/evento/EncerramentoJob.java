package br.com.agendacultural.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Só decide QUANDO rodar. O que fazer está no EventoService, que pode ser testado sem agendador.
 *
 * fixedDelay roda ao iniciar a aplicação e depois a cada intervalo. Assim, o que terminou
 * enquanto ela estava fora do ar é encerrado logo na subida.
 */
@Component
class EncerramentoJob {

    private static final Logger log = LoggerFactory.getLogger(EncerramentoJob.class);

    private final EventoService service;

    EncerramentoJob(EventoService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${app.encerramento.intervalo}")
    void executar() {
        int encerrados = service.encerrarPassados();
        if (encerrados > 0) {
            log.info("Eventos encerrados automaticamente: {}", encerrados);
        }
    }
}
