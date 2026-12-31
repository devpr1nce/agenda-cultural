package br.com.agendacultural.local;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados que vêm do formulário. Separado da entidade para o usuário
 * não conseguir alterar campos como organizador ou slug pelo HTML.
 */
public class LocalForm {

    @NotBlank(message = "Informe o nome do local")
    @Size(max = 120)
    private String nome;

    @Size(max = 2000)
    private String descricao;

    @NotBlank(message = "Informe o endereço")
    @Size(max = 200)
    private String endereco;

    @NotNull(message = "Escolha o bairro")
    private Long bairroId;

    @DecimalMin("-90") @DecimalMax("90")
    // Muitas casas são aceitas, e o banco arredonda. O limite só barra valores como 1e-999999999.
    @Digits(integer = 3, fraction = 30, message = "Coordenada inválida")
    private BigDecimal latitude;

    @DecimalMin("-180") @DecimalMax("180")
    @Digits(integer = 3, fraction = 30, message = "Coordenada inválida")
    private BigDecimal longitude;

    @Size(max = 20)
    private String telefone;

    @Size(max = 80)
    @Pattern(regexp = "^$|^@?[A-Za-z0-9._]+$", message = "Use só o usuário, ex.: @barx")
    private String instagram;

    @Size(max = 200)
    @Pattern(regexp = "^$|^https?://.+", message = "O site deve começar com http:// ou https://")
    private String site;

    public static LocalForm de(Local local) {
        LocalForm f = new LocalForm();
        f.nome = local.getNome();
        f.descricao = local.getDescricao();
        f.endereco = local.getEndereco();
        f.bairroId = local.getBairro().getId();
        f.latitude = local.getLatitude();
        f.longitude = local.getLongitude();
        f.telefone = local.getTelefone();
        f.instagram = local.getInstagram();
        f.site = local.getSite();
        return f;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }
    public Long getBairroId() { return bairroId; }
    public void setBairroId(Long bairroId) { this.bairroId = bairroId; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getInstagram() { return instagram; }
    public void setInstagram(String instagram) { this.instagram = instagram; }
    public String getSite() { return site; }
    public void setSite(String site) { this.site = site; }
}
