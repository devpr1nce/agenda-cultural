package br.com.agendacultural.usuario;

import br.com.agendacultural.shared.RegraNegocioException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** A rota /admin/** exige o papel ADMIN (SecurityConfig). */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final SolicitacaoService solicitacoes;
    private final UsuarioService usuarios;

    public AdminController(SolicitacaoService solicitacoes, UsuarioService usuarios) {
        this.solicitacoes = solicitacoes;
        this.usuarios = usuarios;
    }

    @GetMapping("/solicitacoes")
    public String solicitacoes(Model model) {
        model.addAttribute("solicitacoes", solicitacoes.pendentes());
        return "admin/solicitacoes";
    }

    @PostMapping("/solicitacoes/{id}/aprovar")
    public String aprovar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado admin,
                          RedirectAttributes redirect) {
        return executar(() -> solicitacoes.aprovar(id, admin), "Pedido aprovado.", "/admin/solicitacoes", redirect);
    }

    @PostMapping("/solicitacoes/{id}/rejeitar")
    public String rejeitar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                           @AuthenticationPrincipal UsuarioLogado admin, RedirectAttributes redirect) {
        return executar(() -> solicitacoes.rejeitar(id, motivo, admin), "Pedido recusado.", "/admin/solicitacoes", redirect);
    }

    @GetMapping("/usuarios")
    public String usuarios(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int pagina,
                           Model model) {
        model.addAttribute("q", q);
        model.addAttribute("pagina", usuarios.buscar(q, pagina));
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/desativar")
    public String desativar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado admin,
                            RedirectAttributes redirect) {
        return executar(() -> usuarios.desativar(id, admin), "Conta desativada.", "/admin/usuarios", redirect);
    }

    @PostMapping("/usuarios/{id}/reativar")
    public String reativar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado admin,
                           RedirectAttributes redirect) {
        return executar(() -> usuarios.reativar(id, admin), "Conta reativada.", "/admin/usuarios", redirect);
    }

    private static String executar(Runnable acao, String sucesso, String destino, RedirectAttributes redirect) {
        try {
            acao.run();
            redirect.addFlashAttribute("sucesso", sucesso);
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:" + destino;
    }
}
