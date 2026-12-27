package br.com.agendacultural.evento;

import br.com.agendacultural.catalogo.CategoriaRepository;
import br.com.agendacultural.local.LocalService;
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

/**
 * Área do organizador. A rota /organizador/** já exige o papel ORGANIZADOR ou ADMIN
 * (SecurityConfig), e o service ainda confere se o evento é do usuário logado.
 */
@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

    private final EventoService service;
    private final SerieService serieService;
    private final LocalService localService;
    private final CategoriaRepository categorias;

    public OrganizadorEventoController(EventoService service, SerieService serieService,
                                       LocalService localService, CategoriaRepository categorias) {
        this.service = service;
        this.serieService = serieService;
        this.localService = localService;
        this.categorias = categorias;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("eventos", service.listarDoUsuario(usuario));
        model.addAttribute("series", serieService.listarDoUsuario(usuario));
        return "organizador/eventos/lista";
    }

    @GetMapping("/novo")
    public String novo(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("form", new EventoForm());
        return formulario(null, usuario, model);
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") EventoForm form, BindingResult erros,
                        @AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return formulario(null, usuario, model);
        }
        try {
            if (form.getRepetir() == null) {
                service.criar(form, usuario);
                redirect.addFlashAttribute("sucesso", "Evento criado como rascunho. Publique quando estiver pronto.");
            } else {
                serieService.criar(form, usuario);
                redirect.addFlashAttribute("sucesso",
                        "Série criada como rascunho. Ao publicar a série, todas as datas entram na agenda.");
            }
        } catch (RegraNegocioException e) {
            erros.reject("regra", e.getMessage());
            return formulario(null, usuario, model);
        }
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        Evento evento = service.buscarParaEdicao(id, usuario);
        model.addAttribute("form", service.paraFormulario(evento));
        model.addAttribute("dataDeSerie", evento.getSerie() != null);
        return formulario(id, usuario, model);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") EventoForm form,
                            BindingResult erros, @AuthenticationPrincipal UsuarioLogado usuario,
                            Model model, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return formulario(id, usuario, model);
        }
        try {
            service.atualizar(id, form, usuario);
        } catch (RegraNegocioException e) {
            erros.reject("regra", e.getMessage());
            return formulario(id, usuario, model);
        }
        redirect.addFlashAttribute("sucesso", "Evento atualizado.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        return executar(() -> service.publicar(id, usuario), "Evento publicado.", redirect);
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        return executar(() -> service.cancelar(id, usuario), "Evento cancelado.", redirect);
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                          RedirectAttributes redirect) {
        return executar(() -> service.excluirRascunho(id, usuario), "Rascunho excluído.", redirect);
    }

    private String executar(Runnable acao, String mensagemSucesso, RedirectAttributes redirect) {
        try {
            acao.run();
            redirect.addFlashAttribute("sucesso", mensagemSucesso);
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        // Post/Redirect/Get: recarregar a página não reenvia o formulário.
        return "redirect:/organizador/eventos";
    }

    private String formulario(Long id, UsuarioLogado usuario, Model model) {
        model.addAttribute("eventoId", id);
        model.addAttribute("locais", localService.listarDoUsuario(usuario).stream()
                .filter(l -> l.isAtivo()).toList());
        model.addAttribute("categorias", categorias.findAllByOrderByNomeAsc());
        model.addAttribute("classificacoes", ClassificacaoEtaria.values());
        model.addAttribute("frequencias", Frequencia.values());
        return "organizador/eventos/form";
    }
}
