package br.com.agendacultural.local;

import java.util.List;

import br.com.agendacultural.usuario.UsuarioLogado;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Locais de quem está logado. O admin vê e edita todos. A posse é conferida no LocalService. */
@RestController
@RequestMapping("/api/v1/organizador/locais")
public class OrganizadorLocalApiController {

    public record LocalDoOrganizador(Long id, String slug, String nome, String bairro, boolean ativo) {
    }

    private final LocalService service;

    public OrganizadorLocalApiController(LocalService service) {
        this.service = service;
    }

    @GetMapping
    public List<LocalDoOrganizador> meusLocais(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        return service.listarDoUsuario(usuario).stream()
                .map(l -> new LocalDoOrganizador(l.getId(), l.getSlug(), l.getNome(), l.getBairro().getNome(), l.isAtivo()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void criar(@Valid @RequestBody LocalForm form,
                      @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        service.criar(form, usuario);
    }

    /** Os mesmos campos que o PUT recebe, para preencher o formulário. */
    @GetMapping("/{id}")
    public LocalForm paraEditar(@PathVariable Long id,
                                @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        return LocalForm.de(service.buscarParaEdicao(id, usuario));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void atualizar(@PathVariable Long id, @Valid @RequestBody LocalForm form,
                          @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        service.atualizar(id, form, usuario);
    }

    @PostMapping("/{id}/ativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ativar(@PathVariable Long id,
                       @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        service.reativar(id, usuario);
    }

    @PostMapping("/{id}/desativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable Long id,
                          @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        service.desativar(id, usuario);
    }
}
