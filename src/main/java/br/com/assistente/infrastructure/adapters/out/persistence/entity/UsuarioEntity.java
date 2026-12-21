package br.com.assistente.infrastructure.adapters.out.persistence.entity;

import br.com.assistente.domain.model.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "TB_USUARIO")
public class UsuarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(name = "id_telegram", nullable = false, unique = true)
    private Long idTelegram;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "saldo_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoTotal;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "total_gasto_hoje", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalGastoHoje;

    @Column(name = "total_ganho_hoje", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalGanhoHoje;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    public UsuarioEntity() {
    }

    public static UsuarioEntity fromDomain(Usuario usuario) {
        UsuarioEntity entity = new UsuarioEntity();
        entity.id = usuario.getId();
        entity.idTelegram = usuario.getIdTelegram();
        entity.nome = usuario.getNome();
        entity.saldoTotal = usuario.getSaldoTotal();
        entity.dataReferencia = usuario.getDataReferencia();
        entity.totalGastoHoje = usuario.getTotalGastoHoje();
        entity.totalGanhoHoje = usuario.getTotalGanhoHoje();
        entity.dataCriacao = LocalDateTime.now();
        return entity;
    }

    public void updateFromDomain(Usuario usuario) {
        this.nome = usuario.getNome();
        this.saldoTotal = usuario.getSaldoTotal();
        this.dataReferencia = usuario.getDataReferencia();
        this.totalGastoHoje = usuario.getTotalGastoHoje();
        this.totalGanhoHoje = usuario.getTotalGanhoHoje();
        this.dataAtualizacao = LocalDateTime.now();
    }

    public Usuario toDomain() {
        return new Usuario(
                this.id,
                this.idTelegram,
                this.nome,
                this.saldoTotal,
                this.dataReferencia,
                this.totalGastoHoje,
                this.totalGanhoHoje
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdTelegram() {
        return idTelegram;
    }

    public void setIdTelegram(Long idTelegram) {
        this.idTelegram = idTelegram;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getSaldoTotal() {
        return saldoTotal;
    }

    public void setSaldoTotal(BigDecimal saldoTotal) {
        this.saldoTotal = saldoTotal;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public void setDataReferencia(LocalDate dataReferencia) {
        this.dataReferencia = dataReferencia;
    }

    public BigDecimal getTotalGastoHoje() {
        return totalGastoHoje;
    }

    public void setTotalGastoHoje(BigDecimal totalGastoHoje) {
        this.totalGastoHoje = totalGastoHoje;
    }

    public BigDecimal getTotalGanhoHoje() {
        return totalGanhoHoje;
    }

    public void setTotalGanhoHoje(BigDecimal totalGanhoHoje) {
        this.totalGanhoHoje = totalGanhoHoje;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public void setDataCriacao(LocalDateTime dataCriacao) {
        this.dataCriacao = dataCriacao;
    }

    public LocalDateTime getDataAtualizacao() {
        return dataAtualizacao;
    }

    public void setDataAtualizacao(LocalDateTime dataAtualizacao) {
        this.dataAtualizacao = dataAtualizacao;
    }
}
