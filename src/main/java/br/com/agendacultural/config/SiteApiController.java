package br.com.agendacultural.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** O que a tela precisa saber da configuração: o título da página inicial e o fuso das datas. */
@RestController
@RequestMapping("/api/v1/site")
public class SiteApiController {

    public record SiteResposta(String onde, String zona) {
    }

    private final SiteResposta site;

    public SiteApiController(@Value("${app.onde}") String onde, FormatadorDatas datas) {
        this.site = new SiteResposta(onde, datas.zona().getId());
    }

    @GetMapping
    public SiteResposta site() {
        return site;
    }
}
