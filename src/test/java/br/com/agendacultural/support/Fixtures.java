package br.com.agendacultural.support;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import br.com.agendacultural.catalogo.Bairro;
import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.catalogo.Cidade;
import br.com.agendacultural.evento.ClassificacaoEtaria;
import br.com.agendacultural.evento.DadosEvento;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import org.springframework.test.util.ReflectionTestUtils;

/** Objetos prontos para os testes unitários, sem banco. */
public final class Fixtures {

    public static final Instant AGORA = Instant.parse("2026-12-20T15:00:00Z");

    private Fixtures() {
    }

    public static Usuario usuario(long id, Papel papel) {
        Usuario u = new Usuario("Pessoa " + id, "p" + id + "@teste.com", "hash", papel);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    public static UsuarioLogado logado(Usuario u) {
        return UsuarioLogado.de(u);
    }

    public static Local local(long id, Usuario dono) {
        Local l = new Local(dono, "local-" + id);
        ReflectionTestUtils.setField(l, "id", id);
        ReflectionTestUtils.setField(l, "nome", "Local " + id);
        ReflectionTestUtils.setField(l, "bairro", new Bairro(new Cidade(2704302, "Maceió", "AL"), 2704302007L, "Centro"));
        return l;
    }

    public static DadosEvento dados(Local local, Instant inicio, Instant fim, boolean gratuito, BigDecimal preco) {
        return new DadosEvento(local, new Categoria("Teatro", "teatro"), "Peça", null,
                inicio, fim, gratuito, preco, ClassificacaoEtaria.LIVRE, null);
    }

    public static DadosEvento dadosValidos(Local local) {
        Instant inicio = AGORA.plus(7, ChronoUnit.DAYS);
        return dados(local, inicio, inicio.plus(3, ChronoUnit.HOURS), false, new BigDecimal("30.00"));
    }
}
