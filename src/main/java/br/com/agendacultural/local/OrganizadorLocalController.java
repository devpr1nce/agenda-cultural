package br.com.agendacultural.local;

import br.com.agendacultural.catalogo.BairroRepository;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.usuario.UsuarioLogado;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/organizador/locais")
public class OrganizadorLocalController {

    private final LocalService service;
    private final BairroRepository bairros;

    public OrganizadorLocalController(LocalService service, BairroRepository bairros) {
        this.service = service;
        this.bairros = bairros;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("locais", service.listarDoUsuario(usuario));
        return "organizador/locais/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new LocalForm());
        return formulario(null, model);
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") LocalForm form, BindingResult erros,
                        @AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return formulario(null, model);
        }
        try {
            service.criar(form, usuario);
        } catch (RegraNegocioException e) {
            erros.reject("regra", e.getMessage());
            return formulario(null, model);
        }
        redirect.addFlashAttribute("sucesso", "Local cadastrado.");
        return "redirect:/organizador/locais";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("form", LocalForm.de(service.buscarParaEdicao(id, usuario)));
        return formulario(id, model);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") LocalForm form,
                            BindingResult erros, @AuthenticationPrincipal UsuarioLogado usuario,
                            Model model, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return formulario(id, model);
        }
        try {
            service.atualizar(id, form, usuario);
        } catch (RegraNegocioException e) {
            erros.reject("regra", e.getMessage());
            return formulario(id, model);
        }
        redirect.addFlashAttribute("sucesso", "Local atualizado.");
        return "redirect:/organizador/locais";
    }

    @PostMapping("/{id}/ativo")
    public String alternarAtivo(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                                RedirectAttributes redirect) {
        service.alternarAtivo(id, usuario);
        redirect.addFlashAttribute("sucesso", "Situação do local alterada.");
        return "redirect:/organizador/locais";
    }

    private String formulario(Long id, Model model) {
        model.addAttribute("localId", id);
        model.addAttribute("bairros", bairros.findAllByOrderByNomeAsc());
        return "organizador/locais/form";
    }
}
