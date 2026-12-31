package br.com.agendacultural.usuario;

import br.com.agendacultural.shared.RegraNegocioException;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Onde quem tem conta comum pede para divulgar eventos e acompanha a resposta. */
@Controller
@RequestMapping("/conta/organizador")
public class SolicitacaoController {

    private final SolicitacaoService service;

    public SolicitacaoController(SolicitacaoService service) {
        this.service = service;
    }

    @GetMapping
    public String ver(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        if (usuario.papel() != Papel.USUARIO) {
            return "redirect:/organizador/eventos";
        }
        model.addAttribute("form", new SolicitacaoForm());
        return tela(usuario, model);
    }

    @PostMapping
    public String solicitar(@Valid @ModelAttribute("form") SolicitacaoForm form, BindingResult erros,
                            @AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return tela(usuario, model);
        }
        try {
            service.solicitar(form, usuario);
            redirect.addFlashAttribute("sucesso", "Pedido enviado.");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/conta/organizador";
    }

    private String tela(UsuarioLogado usuario, Model model) {
        model.addAttribute("solicitacao", service.ultimaDe(usuario).orElse(null));
        return "conta/organizador";
    }
}
