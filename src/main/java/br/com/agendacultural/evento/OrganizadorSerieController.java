package br.com.agendacultural.evento;

import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.usuario.UsuarioLogado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ações sobre a série inteira. Cada data continua com as ações de um evento comum. */
@Controller
@RequestMapping("/organizador/series")
public class OrganizadorSerieController {

    private final SerieService service;

    public OrganizadorSerieController(SerieService service) {
        this.service = service;
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        return executar(() -> service.publicar(id, usuario),
                "Série publicada. As próximas datas serão criadas automaticamente.", redirect);
    }

    @PostMapping("/{id}/encerrar")
    public String encerrar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        return executar(() -> service.encerrar(id, usuario),
                "Série encerrada. As datas futuras foram canceladas.", redirect);
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                          RedirectAttributes redirect) {
        return executar(() -> service.excluirRascunho(id, usuario), "Série excluída.", redirect);
    }

    private String executar(Runnable acao, String mensagemSucesso, RedirectAttributes redirect) {
        try {
            acao.run();
            redirect.addFlashAttribute("sucesso", mensagemSucesso);
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/organizador/eventos";
    }
}
