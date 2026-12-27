package br.com.agendacultural.evento;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Padrão de repetição ("toda quinta, 20h") mais o evento base que cada data copia.
 * Cada ocorrência é um Evento independente, então cancelar ou remarcar uma data não mexe nas outras.
 */
@Entity
@Table(name = "serie_evento")
public class SerieEvento {

    /** Regra 6: até onde as datas são geradas com antecedência. */
    static final int SEMANAS_GERADAS = 8;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Frequencia frequencia;

    @Column(name = "primeira_data", nullable = false)
    private LocalDate primeiraData;

    // LOCAL_TIME grava o horário como está. Sem isso, o jdbc.time_zone=UTC converteria 20:00 para
    // 23:00 quando a aplicação roda em uma máquina com o fuso do Brasil.
    @JdbcTypeCode(SqlTypes.LOCAL_TIME)
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "duracao_minutos", nullable = false)
    private int duracaoMinutos;

    @Column(name = "data_limite", nullable = false)
    private LocalDate dataLimite;

    /** Só avança. É o que impede uma data remarcada ou excluída de ser gerada de novo. */
    @Column(name = "proxima_data", nullable = false)
    private LocalDate proximaData;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSerie status = StatusSerie.RASCUNHO;

    @Column(nullable = false, length = 150)
    private String titulo;

    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "local_id")
    private Local local;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(nullable = false)
    private boolean gratuito;

    @Column(name = "preco_minimo", precision = 10, scale = 2)
    private BigDecimal precoMinimo;

    @Enumerated(EnumType.STRING)
    @Column(name = "classificacao_etaria", nullable = false, length = 10)
    private ClassificacaoEtaria classificacaoEtaria;

    @Column(name = "imagem_capa_url", length = 300)
    private String imagemCapaUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por")
    private Usuario criadoPor;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected SerieEvento() {
    }

    /** @param inicio primeira data e horário no fuso da cidade: é ele que se repete, não o instante em UTC. */
    public SerieEvento(Usuario criadoPor, DadosEvento base, Frequencia frequencia, LocalDateTime inicio,
                       LocalDate dataLimite, Instant agora) {
        base.validar();
        if (!base.inicio().isAfter(agora)) {
            throw new RegraNegocioException("A primeira data da série precisa ser no futuro");
        }
        if (dataLimite == null) {
            throw new RegraNegocioException("Informe até quando o evento se repete");
        }
        LocalDate primeira = inicio.toLocalDate();
        if (dataLimite.isBefore(primeira.plusWeeks(frequencia.getSemanas()))) {
            throw new RegraNegocioException("A data limite precisa incluir ao menos uma repetição");
        }
        Duration duracao = Duration.between(base.inicio(), base.fim());
        if (duracao.compareTo(Duration.ofDays(7L * frequencia.getSemanas())) >= 0) {
            throw new RegraNegocioException("O evento precisa terminar antes da próxima repetição");
        }
        this.criadoPor = criadoPor;
        this.frequencia = frequencia;
        this.primeiraData = primeira;
        this.proximaData = primeira;
        this.horaInicio = inicio.toLocalTime();
        this.duracaoMinutos = (int) duracao.toMinutes();
        this.dataLimite = dataLimite;
        this.titulo = base.titulo().trim();
        this.descricao = base.descricao();
        this.local = base.local();
        this.categoria = base.categoria();
        this.gratuito = base.gratuito();
        this.precoMinimo = base.gratuito() ? null : base.precoMinimo();
        this.classificacaoEtaria = base.classificacaoEtaria();
        this.imagemCapaUrl = base.imagemCapaUrl();
    }

    /** Devolve as datas que faltam gerar e avança a série: chamar de novo no mesmo dia devolve vazio. */
    List<LocalDate> avancar(LocalDate hoje) {
        LocalDate base = primeiraData.isAfter(hoje) ? primeiraData : hoje;
        LocalDate fimDaJanela = base.plusWeeks(SEMANAS_GERADAS);
        List<LocalDate> datas = new ArrayList<>();
        while (proximaData.isBefore(fimDaJanela) && !proximaData.isAfter(dataLimite)) {
            datas.add(proximaData);
            proximaData = proximaData.plusWeeks(frequencia.getSemanas());
        }
        return datas;
    }

    /** Copia o evento base para uma data. */
    DadosEvento dadosPara(Instant inicio) {
        return new DadosEvento(local, categoria, titulo, descricao, inicio,
                inicio.plus(Duration.ofMinutes(duracaoMinutos)), gratuito, precoMinimo,
                classificacaoEtaria, imagemCapaUrl);
    }

    void publicar() {
        if (status != StatusSerie.RASCUNHO) {
            throw new RegraNegocioException("Só é possível publicar uma série em rascunho");
        }
        if (!local.isAtivo()) {
            throw new RegraNegocioException("Este local está desativado");
        }
        status = StatusSerie.PUBLICADA;
    }

    void encerrar() {
        if (status != StatusSerie.PUBLICADA) {
            throw new RegraNegocioException("Só é possível encerrar uma série publicada");
        }
        status = StatusSerie.ENCERRADA;
    }

    public boolean isRascunho() {
        return status == StatusSerie.RASCUNHO;
    }

    public boolean isPublicada() {
        return status == StatusSerie.PUBLICADA;
    }

    public boolean podeSerEditadaPor(UsuarioLogado usuario) {
        return local.podeSerEditadoPor(usuario);
    }

    /** Ex.: "Semanal, quinta-feira às 20:00". */
    public String getRepeticao() {
        String dia = primeiraData.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.of("pt", "BR"));
        return frequencia.getDescricao() + ", " + dia + " às " + horaInicio;
    }

    public Long getId() { return id; }
    public Frequencia getFrequencia() { return frequencia; }
    public LocalDate getPrimeiraData() { return primeiraData; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public int getDuracaoMinutos() { return duracaoMinutos; }
    public LocalDate getDataLimite() { return dataLimite; }
    public LocalDate getProximaData() { return proximaData; }
    public StatusSerie getStatus() { return status; }
    public String getTitulo() { return titulo; }
    public Local getLocal() { return local; }
    public Usuario getCriadoPor() { return criadoPor; }
    public Instant getCriadoEm() { return criadoEm; }
}
