package br.com.agendacultural.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Ajustes do OpenAPI. Dele saem os tipos do front-end (frontend/openapi.json). */
@Configuration
public class DocumentacaoApiConfig {

    @Bean
    OpenAPI informacoes() {
        return new OpenAPI()
                .info(new Info().title("Agenda Cultural").version("v1"))
                .servers(List.of(new Server().url("/")));
    }

    /**
     * A API sempre envia todos os campos, mesmo vazios, então todos são obrigatórios no contrato.
     * Os que podem vir nulos são marcados no record com @Schema(nullable = true).
     */
    @Bean
    OpenApiCustomizer camposSemprePresentes() {
        return api -> api.getComponents().getSchemas().values().forEach(DocumentacaoApiConfig::ajustar);
    }

    @SuppressWarnings({"rawtypes", "unchecked"}) // a biblioteca devolve os campos sem tipo
    private static void ajustar(Schema modelo) {
        Map<String, Schema> campos = modelo.getProperties();
        if (campos == null) {
            return;
        }
        modelo.setRequired(new ArrayList<>(campos.keySet()));
        campos.replaceAll((nome, campo) -> campo.getTypes() != null && campo.getTypes().contains("null")
                ? comNulo(campo) : campo);
    }

    /** O springdoc descreve um objeto opcional como "nulo E objeto", que nada satisfaz, e esquece o nulo nos enums. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema comNulo(Schema campo) {
        if (campo.get$ref() == null && campo.getEnum() == null) {
            return campo;
        }
        Schema valor = campo.get$ref() != null
                ? new JsonSchema().$ref(campo.get$ref())
                : new JsonSchema().types(Set.of("string"));
        valor.setEnum(campo.getEnum());
        return new JsonSchema().oneOf(List.of(valor, new JsonSchema().types(Set.of("null"))));
    }
}
