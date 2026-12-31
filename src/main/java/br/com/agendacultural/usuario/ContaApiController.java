package br.com.agendacultural.usuario;
import br.com.agendacultural.shared.TentativasDemaisException;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Criar conta e pedir para divulgar eventos. */
@RestController
@RequestMapping("/api/v1")
public class ContaApiController {

    private final UsuarioService usuarios;
    private final SolicitacaoService solicitacoes;
    private final LimiteTentativas limite;

    public ContaApiController(UsuarioService usuarios, SolicitacaoService solicitacoes, LimiteTentativas limite) {
        this.usuarios = usuarios;
        this.solicitacoes = solicitacoes;
        this.limite = limite;
    }

    /** Nulo para quem nunca pediu. */
    public record SolicitacaoResposta(@Schema(nullable = true) UltimaSolicitacao ultima) {
    }

    public record UltimaSolicitacao(String estabelecimento, StatusSolicitacao status,
                                    @Schema(nullable = true) String motivoRejeicao) {
    }

    /** Não entra na conta: a tela chama POST /sessao em seguida. */
    @PostMapping("/contas")
    @ResponseStatus(HttpStatus.CREATED)
    public void criar(@Valid @RequestBody RegistroForm form, HttpServletRequest request) {
        if (!limite.permiteCadastro(request.getRemoteAddr())) {
            throw new TentativasDemaisException(LimiteTentativas.PRAZO_CADASTRO);
        }
        usuarios.registrar(form);
    }

    @GetMapping("/conta/solicitacao")
    public SolicitacaoResposta solicitacao(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        return new SolicitacaoResposta(solicitacoes.ultimaDe(usuario)
                .map(s -> new UltimaSolicitacao(s.getEstabelecimento(), s.getStatus(), s.getMotivoRejeicao()))
                .orElse(null));
    }

    @PostMapping("/conta/solicitacao")
    @ResponseStatus(HttpStatus.CREATED)
    public void solicitar(@Valid @RequestBody SolicitacaoForm form,
                          @Parameter(hidden = true) @AuthenticationPrincipal UsuarioLogado usuario) {
        solicitacoes.solicitar(form, usuario);
    }
}
