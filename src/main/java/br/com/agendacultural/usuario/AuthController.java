package br.com.agendacultural.usuario;

import java.io.IOException;

import br.com.agendacultural.config.PaginaReact;
import br.com.agendacultural.config.PaginaReact.Cabeca;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Endereços da conta. As telas são do React, e os dados passam pela API. */
@Controller
public class AuthController {

    private final PaginaReact pagina;

    public AuthController(PaginaReact pagina) {
        this.pagina = pagina;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/eventos";
    }

    @GetMapping("/login")
    public ResponseEntity<String> login() throws IOException {
        return pagina.abrir(new Cabeca("Entrar", "Entre na sua conta da Agenda Cultural.", null));
    }

    @GetMapping("/registro")
    public ResponseEntity<String> registro() throws IOException {
        return pagina.abrir(new Cabeca("Criar conta", "Crie uma conta para divulgar seus eventos.", null));
    }

    @GetMapping("/conta/organizador")
    public ResponseEntity<String> divulgar() throws IOException {
        return pagina.abrir(new Cabeca("Divulgar eventos", "Peça para divulgar os eventos do seu espaço.", null));
    }
}
