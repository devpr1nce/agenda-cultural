package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

import br.com.agendacultural.catalogo.Categoria;
import br.com.agendacultural.local.Local;
import br.com.agendacultural.shared.RegraNegocioException;
import br.com.agendacultural.usuario.Usuario;
import br.com.agendacultural.usuario.UsuarioLogado;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * As regras de negócio moram aqui, na própria entidade ("modelo rico").
 * Assim nenhum caminho do sistema consegue criar um evento inválido.
 */
@Entity
@Table(name = "evento")
public class Evento {

    private static final Set<StatusEvento> EDITAVEIS = EnumSet.of(StatusEvento.RASCUNHO, StatusEvento.PUBLICADO);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, unique = true, length = 180)
    private String slug;

    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "local_id")
    private Local local;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serie_id")
    private SerieEvento serie;

    /** A data que a série previa. Não muda quando o evento é remarcado. */
    @Column(name = "data_prevista", updatable = false)
    private LocalDate dataPrevista;

    /** Início que o público conhecia antes da remarcação; null se não foi remarcado. */
    @Column(name = "remarcado_de")
    private Instant remarcadoDe;

    // Instant = um ponto exato no tempo, sempre em UTC. O fuso só entra na tela.
    @Column(nullable = false)
    private Instant inicio;

    @Column(nullable = false)
    private Instant fim;

    @Column(nullable = false)
    private boolean gratuito;

    @Column(name = "preco_minimo", precision = 10, scale = 2)
    private BigDecimal precoMinimo;

    @Enumerated(EnumType.STRING)
    @Column(name = "classificacao_etaria", nullable = false, length = 10)
    private ClassificacaoEtaria classificacaoEtaria = ClassificacaoEtaria.LIVRE;

    @Column(name = "imagem_capa_url", length = 300)
    private String imagemCapaUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusEvento status = StatusEvento.RASCUNHO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por")
    private Usuario criadoPor;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    protected Evento() {
    }

    public Evento(Usuario criadoPor, String slug, DadosEvento dados) {
        this.criadoPor = criadoPor;
        this.slug = slug;
        aplicar(dados);
    }

    /** Uma data de uma série. */
    Evento(SerieEvento serie, LocalDate dataPrevista, String slug, DadosEvento dados) {
        this(serie.getCriadoPor(), slug, dados);
        this.serie = serie;
        this.dataPrevista = dataPrevista;
    }

    public void atualizar(DadosEvento dados, Instant agora) {
        if (!EDITAVEIS.contains(status)) {
            throw new RegraNegocioException("Evento " + status.getDescricao().toLowerCase() + " não pode ser editado");
        }
        // Publicado com fim no passado seria encerrado na próxima rodada do job, e encerrado não volta.
        // Um erro de digitação na data não pode ter esse efeito.
        if (status == StatusEvento.PUBLICADO && !dados.fim().isAfter(agora)) {
            throw new RegraNegocioException("Um evento publicado precisa terminar no futuro");
        }
        Instant inicioAnterior = inicio;
        aplicar(dados);
        registrarRemarcacao(inicioAnterior);
    }

    /** Guarda só o primeiro início divulgado, mesmo que a data mude mais de uma vez. */
    private void registrarRemarcacao(Instant inicioAnterior) {
        if (serie == null || status != StatusEvento.PUBLICADO || inicio.equals(inicioAnterior)) {
            return;
        }
        if (remarcadoDe == null) {
            remarcadoDe = inicioAnterior;
        } else if (inicio.equals(remarcadoDe)) {
            remarcadoDe = null; // voltou para a data original
        }
    }

    private void aplicar(DadosEvento d) {
        d.validar();
        this.local = d.local();
        this.categoria = d.categoria();
        this.titulo = d.titulo().trim();
        this.descricao = d.descricao();
        this.inicio = d.inicio();
        this.fim = d.fim();
        this.gratuito = d.gratuito();
        this.precoMinimo = d.gratuito() ? null : d.precoMinimo();
        this.classificacaoEtaria = d.classificacaoEtaria();
        this.imagemCapaUrl = d.imagemCapaUrl();
    }

    /** Regra 1 (parte 2): só publica evento que ainda não começou. */
    public void publicar(Instant agora) {
        if (status != StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Só é possível publicar um rascunho");
        }
        if (serie != null && !serie.isPublicada()) {
            throw new RegraNegocioException("Publique a série para publicar as suas datas");
        }
        if (!inicio.isAfter(agora)) {
            throw new RegraNegocioException("Não é possível publicar um evento que já começou");
        }
        status = StatusEvento.PUBLICADO;
    }

    /**
     * Regra 9: cancelado não some, continua visível com a marca de cancelado.
     * Por isso só cancela o que já foi publicado: cancelar um rascunho
     * tornaria público algo que nunca foi divulgado. Rascunho se exclui.
     */
    public void cancelar() {
        if (status != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Só é possível cancelar um evento publicado");
        }
        status = StatusEvento.CANCELADO;
    }

    public boolean isRascunho() {
        return status == StatusEvento.RASCUNHO;
    }

    public boolean podeSerEditadoPor(UsuarioLogado usuario) {
        return local.podeSerEditadoPor(usuario);
    }

    public boolean isEditavel() {
        return EDITAVEIS.contains(status);
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getSlug() { return slug; }
    public String getDescricao() { return descricao; }
    public Local getLocal() { return local; }
    public Categoria getCategoria() { return categoria; }
    public SerieEvento getSerie() { return serie; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public Instant getRemarcadoDe() { return remarcadoDe; }
    public Instant getInicio() { return inicio; }
    public Instant getFim() { return fim; }
    public boolean isGratuito() { return gratuito; }
    public BigDecimal getPrecoMinimo() { return precoMinimo; }
    public ClassificacaoEtaria getClassificacaoEtaria() { return classificacaoEtaria; }
    public String getImagemCapaUrl() { return imagemCapaUrl; }
    public StatusEvento getStatus() { return status; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
