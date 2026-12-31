package br.com.agendacultural.shared;

import java.time.Duration;

/** Limite de tentativas atingido. A API responde 429 e informa a espera máxima. */
public class TentativasDemaisException extends RuntimeException {

    private final Duration espera;

    public TentativasDemaisException(Duration espera) {
        super("Muitas tentativas. Aguarde até " + espera.toMinutes() + " minutos e tente de novo");
        this.espera = espera;
    }

    public Duration getEspera() { return espera; }
}
