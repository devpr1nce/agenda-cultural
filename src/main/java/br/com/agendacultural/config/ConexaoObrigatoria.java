package br.com.agendacultural.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Profiles;
import org.springframework.util.PlaceholderResolutionException;

/**
 * Fora do perfil dev, impede a aplicação de subir sem a conexão do banco ou com a senha pública do repositório.
 * Roda antes de tudo (registrada em META-INF/spring.factories), então nada chega a tentar conectar.
 */
public class ConexaoObrigatoria implements EnvironmentPostProcessor {

    private static final String SENHA_PUBLICA = "agenda";
    private static final Map<String, String> OBRIGATORIAS = Map.of(
            "spring.datasource.url", "DB_URL",
            "spring.datasource.username", "DB_USER",
            "spring.datasource.password", "DB_PASSWORD");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment ambiente, SpringApplication aplicacao) {
        if (ambiente.acceptsProfiles(Profiles.of("dev"))) {
            return;
        }
        List<String> faltando = new ArrayList<>();
        OBRIGATORIAS.forEach((propriedade, variavel) -> {
            if (!preenchida(ambiente, propriedade)) {
                faltando.add(variavel);
            }
        });
        if (!faltando.isEmpty()) {
            throw new IllegalStateException("Defina as variáveis de ambiente " + String.join(", ", faltando.stream().sorted().toList())
                    + ". Para desenvolver na sua máquina, use SPRING_PROFILES_ACTIVE=dev.");
        }
        if (SENHA_PUBLICA.equals(ambiente.getProperty("spring.datasource.password"))) {
            throw new IllegalStateException("DB_PASSWORD usa a senha de exemplo, que é pública no repositório. Escolha outra.");
        }
    }

    private static boolean preenchida(ConfigurableEnvironment ambiente, String propriedade) {
        try {
            String valor = ambiente.getProperty(propriedade);
            return valor != null && !valor.isBlank();
        } catch (PlaceholderResolutionException e) {
            return false; // a variável citada em application.yml não existe
        }
    }
}
