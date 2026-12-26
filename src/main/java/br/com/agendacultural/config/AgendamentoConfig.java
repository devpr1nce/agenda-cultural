package br.com.agendacultural.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o @Scheduled. Sem esta anotação, os métodos agendados são ignorados em silêncio. */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
