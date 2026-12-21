package br.com.agendacultural.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.catalogo.CategoriaRepository;
import br.com.agendacultural.config.FormatadorDatas;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.local.LocalService;
import br.com.agendacultural.support.Fixtures;
import br.com.agendacultural.usuario.Papel;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import br.com.agendacultural.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Mockito substitui os repositórios: testamos só a lógica do service. */
@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock EventoRepository eventos;
    @Mock LocalService localService;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;

    EventoService service;
    Usuario dono = Fixtures.usuario(1, Papel.ORGANIZADOR);
    UsuarioLogado donoLogado = Fixtures.logado(dono);

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(Fixtures.AGORA, ZoneOffset.UTC);
        service = new EventoService(eventos, localService, categorias, usuarios,
                new FormatadorDatas("America/Sao_Paulo"), relogio, 12);
    }

    private EventoForm form() {
        EventoForm f = new EventoForm();
        f.setLocalId(10L);
        f.setCategoriaId(1L);
        f.setTitulo("Forró do Bar X");
        f.setInicio(LocalDateTime.of(2026, 12, 27, 20, 0));
        f.setFim(LocalDateTime.of(2026, 12, 27, 23, 0));
        f.setPrecoMinimo(new BigDecimal("20"));
        return f;
    }

    @Test
    void criaComSlugDoTituloEDataESufixoSeRepetido() {
        Local local = Fixtures.local(10, dono);
        when(localService.buscarParaEdicao(10L, donoLogado)).thenReturn(local);
        when(categorias.findById(1L)).thenReturn(Optional.of(new Categoria("Música", "musica")));
        when(usuarios.getReferenceById(1L)).thenReturn(dono);
        when(eventos.existsBySlug("forro-do-bar-x-2026-12-27")).thenReturn(true);
        when(eventos.existsBySlug("forro-do-bar-x-2026-12-27-2")).thenReturn(false);
        when(eventos.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Evento criado = service.criar(form(), donoLogado);

        assertThat(criado.getSlug()).isEqualTo("forro-do-bar-x-2026-12-27-2");
        // 20h em São Paulo (UTC-3) = 23h em UTC
        assertThat(criado.getInicio()).hasToString("2026-12-27T23:00:00Z");
    }

    @Test
    void naoCriaEventoEmLocalDeOutroOrganizador() {
        UsuarioLogado intruso = Fixtures.logado(Fixtures.usuario(2, Papel.ORGANIZADOR));
        when(localService.buscarParaEdicao(10L, intruso)).thenThrow(new AccessDeniedException("não é seu"));

        assertThatThrownBy(() -> service.criar(form(), intruso)).isInstanceOf(AccessDeniedException.class);
        verify(eventos, never()).existsBySlug(anyString());
        verify(eventos, never()).save(any());
    }
}
