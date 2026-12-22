package br.com.agendacultural.usuario;

import br.com.agendacultural.shared.RegraNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/eventos";
    }

    /** O POST /login é tratado pelo próprio Spring Security. */
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("form", new RegistroForm());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult erros,
                            RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return "auth/registro";
        }
        try {
            service.registrar(form);
        } catch (RegraNegocioException e) {
            erros.rejectValue("email", "duplicado", e.getMessage());
            return "auth/registro";
        }
        redirect.addFlashAttribute("sucesso", "Conta criada. Faça login para continuar.");
        return "redirect:/login";
    }
}
