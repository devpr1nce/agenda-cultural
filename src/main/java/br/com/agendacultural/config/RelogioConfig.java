package br.com.agendacultural.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Injetar um Clock em vez de chamar Instant.now() direto permite
 * "congelar o tempo" nos testes (ex.: testar a regra de publicação).
 */
@Configuration
public class RelogioConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
