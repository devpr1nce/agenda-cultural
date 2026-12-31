package br.com.agendacultural.local;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados que vêm do formulário. Separado da entidade para o usuário
 * não conseguir alterar campos como organizador ou slug.
 */
public class LocalForm {

    @NotBlank(message = "Informe o nome do local")
    @Size(max = 120, message = "Use até 120 caracteres")
    private String nome;

    @Size(max = 2000, message = "Use até 2000 caracteres")
    @Schema(nullable = true)
    private String descricao;

    @NotBlank(message = "Informe o endereço")
    @Size(max = 200, message = "Use até 200 caracteres")
    private String endereco;

    @NotNull(message = "Escolha o bairro")
    private Long bairroId;

    @DecimalMin(value = "-90", message = "A latitude vai de -90 a 90")
    @DecimalMax(value = "90", message = "A latitude vai de -90 a 90")
    // Muitas casas são aceitas, e o banco arredonda. O limite só barra valores como 1e-999999999.
    @Digits(integer = 3, fraction = 30, message = "Coordenada inválida")
    @Schema(nullable = true)
    private BigDecimal latitude;

    @DecimalMin(value = "-180", message = "A longitude vai de -180 a 180")
    @DecimalMax(value = "180", message = "A longitude vai de -180 a 180")
    @Digits(integer = 3, fraction = 30, message = "Coordenada inválida")
    @Schema(nullable = true)
    private BigDecimal longitude;

    @Size(max = 20, message = "Use até 20 caracteres")
    @Schema(nullable = true)
    private String telefone;

    @Size(max = 80, message = "Use até 80 caracteres")
    @Pattern(regexp = "^$|^@?[A-Za-z0-9._]+$", message = "Use só o usuário, ex.: @barx")
    @Schema(nullable = true)
    private String instagram;

    @Size(max = 200, message = "Use até 200 caracteres")
    @Pattern(regexp = "^$|^https?://.+", message = "O site deve começar com http:// ou https://")
    @Schema(nullable = true)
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
