package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Bean Validation cuida do formato (campo vazio, tamanho, número negativo).
 * Regras que envolvem mais de um campo ficam na entidade Evento.
 */
public class EventoForm {

    /** Formato enviado pelo <input type="datetime-local">. */
    public static final String FORMATO_DATA_HORA = "yyyy-MM-dd'T'HH:mm";

    @NotNull(message = "Escolha o local")
    private Long localId;

    @NotNull(message = "Escolha a categoria")
    private Long categoriaId;

    @NotBlank(message = "Informe o título")
    @Size(max = 150)
    private String titulo;

    @Size(max = 5000)
    private String descricao;

    @NotNull(message = "Informe o início")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime inicio;

    @NotNull(message = "Informe o fim")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime fim;

    private boolean gratuito;

    @DecimalMin(value = "0", message = "O preço não pode ser negativo")
    // Mesmo tamanho da coluna: NUMERIC(10, 2).
    @Digits(integer = 8, fraction = 2, message = "Use um preço de até 99.999.999,99, com no máximo duas casas decimais")
    private BigDecimal precoMinimo;

    @NotNull(message = "Escolha a classificação etária")
    private ClassificacaoEtaria classificacaoEtaria = ClassificacaoEtaria.LIVRE;

    /** Sem aspas, parênteses, espaços e barras invertidas: evita injeção de CSS caso a URL seja usada em url('...'). */
    @Size(max = 300)
    @Pattern(regexp = "^$|^(https?://|/img/)[^\\s\"'()\\\\]+$",
            message = "Use uma URL http:// ou https://, ou uma imagem do projeto em /img/, "
                    + "sem aspas, parênteses, espaços ou barras invertidas (troque parênteses por %28 e %29)")
    private String imagemCapaUrl;

    /** null = não repete. Só vale na criação: depois, cada data é editada sozinha. */
    private Frequencia repetir;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate repetirAte;

    public Frequencia getRepetir() { return repetir; }
    public void setRepetir(Frequencia repetir) { this.repetir = repetir; }
    public LocalDate getRepetirAte() { return repetirAte; }
    public void setRepetirAte(LocalDate repetirAte) { this.repetirAte = repetirAte; }
    public Long getLocalId() { return localId; }
    public void setLocalId(Long localId) { this.localId = localId; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }
    public LocalDateTime getFim() { return fim; }
    public void setFim(LocalDateTime fim) { this.fim = fim; }
    public boolean isGratuito() { return gratuito; }
    public void setGratuito(boolean gratuito) { this.gratuito = gratuito; }
    public BigDecimal getPrecoMinimo() { return precoMinimo; }
    public void setPrecoMinimo(BigDecimal precoMinimo) { this.precoMinimo = precoMinimo; }
    public ClassificacaoEtaria getClassificacaoEtaria() { return classificacaoEtaria; }
    public void setClassificacaoEtaria(ClassificacaoEtaria c) { this.classificacaoEtaria = c; }
    public String getImagemCapaUrl() { return imagemCapaUrl; }
    public void setImagemCapaUrl(String imagemCapaUrl) { this.imagemCapaUrl = imagemCapaUrl; }
}
