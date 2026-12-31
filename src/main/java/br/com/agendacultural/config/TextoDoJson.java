package br.com.agendacultural.config;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import org.springframework.boot.jackson.JsonComponent;

/** O PostgreSQL não aceita o caractere nulo em textos. O firewall só o recusa nos parâmetros, e não no corpo JSON. */
@JsonComponent
public class TextoDoJson extends StdScalarDeserializer<String> {

    public TextoDoJson() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
        String texto = StringDeserializer.instance.deserialize(json, contexto);
        if (texto != null && texto.indexOf('\0') >= 0) {
            throw contexto.weirdStringException(texto, String.class, "caractere nulo");
        }
        return texto;
    }
}
