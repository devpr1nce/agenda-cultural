package br.com.agendacultural.usuario;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

/**
 * Freia quem testa senhas ou cria contas em massa.
 *
 * O bloqueio da conta vale só para o endereço que errou. Se valesse para todos,
 * qualquer pessoa trancaria a conta de outra só errando a senha dela.
 * A contagem fica na memória, como a sessão: reiniciar a aplicação zera tudo.
 */
@Component
public class LimiteTentativas {

    static final int LOGINS_POR_CONTA = 5;
    static final int LOGINS_POR_ENDERECO = 30;
    static final int CADASTROS_POR_ENDERECO = 20;
    static final Duration PRAZO_LOGIN = Duration.ofMinutes(15);
    static final Duration PRAZO_CADASTRO = Duration.ofHours(1);

    private static final int TAMANHO_MAXIMO_EMAIL = 160;

    private final Cache<String, AtomicInteger> loginsPorConta;
    private final Cache<String, AtomicInteger> loginsPorEndereco;
    private final Cache<String, AtomicInteger> cadastrosPorEndereco;

    public LimiteTentativas(Clock clock) {
        loginsPorConta = contador(clock, PRAZO_LOGIN);
        loginsPorEndereco = contador(clock, PRAZO_LOGIN);
        cadastrosPorEndereco = contador(clock, PRAZO_CADASTRO);
    }

    /** O prazo corre desde a primeira tentativa. O tamanho máximo impede um ataque de esgotar a memória. */
    private static Cache<String, AtomicInteger> contador(Clock clock, Duration prazo) {
        return Caffeine.newBuilder()
                .expireAfterWrite(prazo)
                .maximumSize(100_000)
                .ticker(() -> TimeUnit.MILLISECONDS.toNanos(clock.millis()))
                .build();
    }

    /**
     * Conta a tentativa antes de conferir a senha, e não depois do erro. Senão, muitos pedidos
     * ao mesmo tempo passariam todos antes de o primeiro erro ser registrado.
     */
    public boolean permiteLogin(String email, String ip) {
        return contar(loginsPorEndereco, rede(ip), LOGINS_POR_ENDERECO)
                && contar(loginsPorConta, conta(email, ip), LOGINS_POR_CONTA);
    }

    /** Zera a conta, mas devolve só esta tentativa ao endereço: os erros em outras contas continuam valendo. */
    public void loginCerto(String email, String ip) {
        loginsPorConta.invalidate(conta(email, ip));
        AtomicInteger doEndereco = loginsPorEndereco.getIfPresent(rede(ip));
        if (doEndereco != null) {
            doEndereco.updateAndGet(n -> Math.max(0, n - 1));
        }
    }

    public boolean permiteCadastro(String ip) {
        return contar(cadastrosPorEndereco, rede(ip), CADASTROS_POR_ENDERECO);
    }

    @EventListener
    void aoEntrar(AuthenticationSuccessEvent evento) {
        if (evento.getAuthentication().getDetails() instanceof WebAuthenticationDetails detalhes) {
            loginCerto(evento.getAuthentication().getName(), detalhes.getRemoteAddress());
        }
    }

    private static boolean contar(Cache<String, AtomicInteger> cache, String chave, int limite) {
        return cache.get(chave, k -> new AtomicInteger()).incrementAndGet() <= limite;
    }

    private static String conta(String email, String ip) {
        String normalizado = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        // Nenhum e-mail cadastrado passa deste tamanho. Cortar evita guardar textos enormes.
        return normalizado.substring(0, Math.min(normalizado.length(), TAMANHO_MAXIMO_EMAIL)) + "|" + rede(ip);
    }

    /** Em IPv6 conta a faixa /64, que costuma pertencer a um só cliente. Senão bastaria trocar de endereço. */
    private static String rede(String ip) {
        if (ip.indexOf(':') < 0) {
            return ip;
        }
        try {
            // Com ":" o Java só interpreta o texto; nunca consulta o DNS.
            InetAddress endereco = InetAddress.getByName(ip);
            return endereco instanceof Inet6Address
                    ? HexFormat.of().formatHex(Arrays.copyOf(endereco.getAddress(), 8))
                    : endereco.getHostAddress();
        } catch (UnknownHostException e) {
            return ip;
        }
    }
}
