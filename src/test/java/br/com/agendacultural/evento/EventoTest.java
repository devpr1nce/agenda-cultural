package br.com.agendacultural.evento;

import static br.com.agendacultural.support.Fixtures.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;

import br.com.agendacultural.local.Local;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.support.Fixtures;
import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import org.junit.jupiter.api.Test;

/** Testes de regra de negócio puros: sem Spring, sem banco, rodam em milissegundos. */
class EventoTest {

    private final Usuario dono = Fixtures.usuario(1, Papel.ORGANIZADOR);
    private final Local local = Fixtures.local(10, dono);

    @Test
    void naoAceitaFimAntesDoInicio() {
        var inicio = AGORA.plus(1, ChronoUnit.DAYS);
        var dados = Fixtures.dados(local, inicio, inicio.minus(1, ChronoUnit.HOURS), true, null);

        assertThatThrownBy(() -> new Evento(dono, "slug", dados))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("fim");
    }

    @Test
    void eventoGratuitoNaoAceitaPreco() {
        var inicio = AGORA.plus(1, ChronoUnit.DAYS);
        var dados = Fixtures.dados(local, inicio, inicio.plus(2, ChronoUnit.HOURS), true, new BigDecimal("10"));

        assertThatThrownBy(() -> new Evento(dono, "slug", dados))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("gratuito");
    }

    @Test
    void eventoPagoExigePreco() {
        var inicio = AGORA.plus(1, ChronoUnit.DAYS);
        var dados = Fixtures.dados(local, inicio, inicio.plus(2, ChronoUnit.HOURS), false, null);

        assertThatThrownBy(() -> new Evento(dono, "slug", dados))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void nasceComoRascunhoEPublicaSeAindaNaoComecou() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.RASCUNHO);

        evento.publicar(AGORA);

        assertThat(evento.getStatus()).isEqualTo(StatusEvento.PUBLICADO);
    }

    @Test
    void naoPublicaEventoQueJaComecou() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));
        var depoisDoInicio = evento.getInicio().plus(1, ChronoUnit.MINUTES);

        assertThatThrownBy(() -> evento.publicar(depoisDoInicio))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void rascunhoNaoPodeSerCancelado() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));

        // Cancelado é público: cancelar um rascunho vazaria conteúdo não divulgado
        assertThatThrownBy(evento::cancelar).isInstanceOf(RegraNegocioException.class);
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
    }

    @Test
    void canceladoNaoPodeSerEditadoNemCanceladoDeNovo() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));
        evento.publicar(AGORA);
        evento.cancelar();

        assertThat(evento.isEditavel()).isFalse();
        assertThatThrownBy(evento::cancelar).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> evento.atualizar(Fixtures.dadosValidos(local), AGORA))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void publicadoNaoPodeSerEditadoParaTerminarNoPassado() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));
        evento.publicar(AGORA);
        var fimOriginal = evento.getFim();
        var terminaAgora = Fixtures.dados(local, AGORA.minus(2, ChronoUnit.HOURS), AGORA, true, null);

        assertThatThrownBy(() -> evento.atualizar(terminaAgora, AGORA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("futuro");
        assertThat(evento.getFim()).isEqualTo(fimOriginal);
    }

    @Test
    void publicadoEmAndamentoContinuaEditavel() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));
        evento.publicar(AGORA);
        var emAndamento = Fixtures.dados(local, AGORA.minus(1, ChronoUnit.HOURS),
                AGORA.plus(1, ChronoUnit.HOURS), true, null);

        evento.atualizar(emAndamento, AGORA);

        assertThat(evento.getFim()).isEqualTo(emAndamento.fim());
    }

    @Test
    void somenteDonoOuAdminPodemEditar() {
        var evento = new Evento(dono, "slug", Fixtures.dadosValidos(local));

        assertThat(evento.podeSerEditadoPor(Fixtures.logado(dono))).isTrue();
        assertThat(evento.podeSerEditadoPor(Fixtures.logado(Fixtures.usuario(2, Papel.ORGANIZADOR)))).isFalse();
        assertThat(evento.podeSerEditadoPor(Fixtures.logado(Fixtures.usuario(3, Papel.ADMIN)))).isTrue();
    }
}
