package br.com.agendacultural.local;

import java.io.IOException;

import br.com.agendacultural.config.PaginaReact;
import br.com.agendacultural.config.PaginaReact.Cabeca;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Endereços dos locais do organizador. As telas são do React, e os dados vêm de OrganizadorLocalApiController. */
@Controller
public class OrganizadorLocalController {

    private final PaginaReact pagina;

    public OrganizadorLocalController(PaginaReact pagina) {
        this.pagina = pagina;
    }

    @GetMapping({"/organizador/locais", "/organizador/locais/novo", "/organizador/locais/{id}/editar"})
    public ResponseEntity<String> locais() throws IOException {
        return pagina.abrir(new Cabeca("Meus locais", "Cadastre e edite os seus locais.", null));
    }
}
