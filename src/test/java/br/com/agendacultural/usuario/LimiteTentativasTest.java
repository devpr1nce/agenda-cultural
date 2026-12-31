package br.com.agendacultural.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LimiteTentativasTest {

    private final RelogioManual relogio = new RelogioManual();
    private final LimiteTentativas limite = new LimiteTentativas(relogio);

    @Test
    void bloqueiaASextaTentativaNaMesmaContaAteOPrazoAcabar() {
        for (int i = 0; i < 5; i++) {
            assertThat(limite.permiteLogin("ana@teste.com", "1.1.1.1")).isTrue();
        }
        assertThat(limite.permiteLogin(" ANA@teste.com ", "1.1.1.1")).isFalse();

        relogio.avancar(Duration.ofMinutes(16));
        assertThat(limite.permiteLogin("ana@teste.com", "1.1.1.1")).isTrue();
    }

    @Test
    void insistirBloqueadoNaoAumentaAEspera() {
        for (int i = 0; i < 6; i++) {
            limite.permiteLogin("ana@teste.com", "1.1.1.1");
        }
        relogio.avancar(Duration.ofMinutes(10));
        assertThat(limite.permiteLogin("ana@teste.com", "1.1.1.1")).isFalse();
        relogio.avancar(Duration.ofMinutes(6));
        assertThat(limite.permiteLogin("ana@teste.com", "1.1.1.1")).isTrue();
    }

    /** Senão, qualquer pessoa trancaria a conta de outra só errando a senha. */
    @Test
    void bloqueioNaoAtingeODonoDaContaEmOutroEndereco() {
        for (int i = 0; i < 6; i++) {
            limite.permiteLogin("ana@teste.com", "1.1.1.1");
        }
        assertThat(limite.permiteLogin("ana@teste.com", "2.2.2.2")).isTrue();
    }

    @Test
    void mesmoEnderecoTestandoVariasContasEBloqueado() {
        for (int i = 0; i < 30; i++) {
            assertThat(limite.permiteLogin("conta" + i + "@teste.com", "1.1.1.1")).isTrue();
        }
        assertThat(limite.permiteLogin("outra@teste.com", "1.1.1.1")).isFalse();
    }

    @Test
    void loginCertoZeraAContaENaoGastaOLimiteDoEndereco() {
        for (int i = 0; i < 100; i++) {
            assertThat(limite.permiteLogin("ana@teste.com", "1.1.1.1")).isTrue();
            limite.loginCerto("ana@teste.com", "1.1.1.1");
        }
    }

    /** Quem tem uma conta válida não pode usá-la para continuar testando as dos outros. */
    @Test
    void loginCertoNaoPerdoaErrosEmOutrasContas() {
        for (int i = 0; i < 30; i++) {
            limite.permiteLogin("conta" + i + "@teste.com", "1.1.1.1");
            limite.permiteLogin("minha@teste.com", "1.1.1.1");
            limite.loginCerto("minha@teste.com", "1.1.1.1");
        }
        assertThat(limite.permiteLogin("outra@teste.com", "1.1.1.1")).isFalse();
    }

    @Test
    void limitaCadastrosPorEndereco() {
        for (int i = 0; i < 20; i++) {
            assertThat(limite.permiteCadastro("1.1.1.1")).isTrue();
        }
        assertThat(limite.permiteCadastro("1.1.1.1")).isFalse();
        assertThat(limite.permiteCadastro("2.2.2.2")).isTrue();
    }

    /** Em IPv6, uma única casa recebe uma faixa /64 inteira de endereços. */
    @Test
    void contaIpv6PelaFaixaDaRede() {
        for (int i = 0; i < 20; i++) {
            limite.permiteCadastro("2001:db8:1:2::" + Integer.toHexString(i + 1));
        }
        assertThat(limite.permiteCadastro("2001:db8:1:2:aaaa::1")).isFalse();
        assertThat(limite.permiteCadastro("2001:db8:1:3::1")).isTrue();
    }

    private static class RelogioManual extends Clock {
        private Instant agora = Instant.parse("2026-12-31T12:00:00Z");

        void avancar(Duration d) { agora = agora.plus(d); }

        @Override public Instant instant() { return agora; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
    }
}
