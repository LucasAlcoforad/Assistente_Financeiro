package br.com.assistente.infrastructure.adapters.out.persistence.entity;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "TB_COMPROMISSO_RECORRENTE")
public class CompromissoRecorrenteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_compromisso")
    private Long id;

    @Column(name = "id_usuario", nullable = false)
    private Long usuarioId;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @Column(name = "categoria", length = 100)
    private String categoria;

    @Column(name = "valor", nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_fluxo", nullable = false, length = 20)
    private TipoFluxo tipoFluxo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_recorrencia", nullable = false, length = 20)
    private TipoRecorrencia tipoRecorrencia;

    @Column(name = "parcelas_totais")
    private Integer parcelasTotais;

    @Column(name = "parcelas_restantes")
    private Integer parcelasRestantes;

    @Column(name = "dia_vencimento")
    private Integer diaVencimento;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    public CompromissoRecorrenteEntity() {
    }

    public static CompromissoRecorrenteEntity fromDomain(CompromissoRecorrente compromisso) {
        CompromissoRecorrenteEntity entity = new CompromissoRecorrenteEntity();
        entity.id = compromisso.getId();
        entity.usuarioId = compromisso.getUsuarioId();
        entity.descricao = compromisso.getDescricao();
        entity.categoria = compromisso.getCategoria();
        entity.valor = compromisso.getValor();
        entity.tipoFluxo = compromisso.getTipoFluxo();
        entity.tipoRecorrencia = compromisso.getTipoRecorrencia();
        entity.parcelasTotais = compromisso.getParcelasTotais();
        entity.parcelasRestantes = compromisso.getParcelasRestantes();
        entity.diaVencimento = compromisso.getDiaVencimento();
        entity.ativo = compromisso.isAtivo();
        entity.dataInicio = compromisso.getDataInicio();
        return entity;
    }

    public void updateFromDomain(CompromissoRecorrente compromisso) {
        this.usuarioId = compromisso.getUsuarioId();
        this.descricao = compromisso.getDescricao();
        this.categoria = compromisso.getCategoria();
        this.valor = compromisso.getValor();
        this.tipoFluxo = compromisso.getTipoFluxo();
        this.tipoRecorrencia = compromisso.getTipoRecorrencia();
        this.parcelasTotais = compromisso.getParcelasTotais();
        this.parcelasRestantes = compromisso.getParcelasRestantes();
        this.diaVencimento = compromisso.getDiaVencimento();
        this.ativo = compromisso.isAtivo();
        this.dataInicio = compromisso.getDataInicio();
    }

    public CompromissoRecorrente toDomain() {
        return new CompromissoRecorrente(
                this.id,
                this.usuarioId,
                this.descricao,
                this.categoria,
                this.valor,
                this.tipoFluxo,
                this.tipoRecorrencia,
                this.parcelasTotais,
                this.parcelasRestantes,
                this.diaVencimento,
                this.ativo,
                this.dataInicio
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public TipoFluxo getTipoFluxo() {
        return tipoFluxo;
    }

    public void setTipoFluxo(TipoFluxo tipoFluxo) {
        this.tipoFluxo = tipoFluxo;
    }

    public TipoRecorrencia getTipoRecorrencia() {
        return tipoRecorrencia;
    }

    public void setTipoRecorrencia(TipoRecorrencia tipoRecorrencia) {
        this.tipoRecorrencia = tipoRecorrencia;
    }

    public Integer getParcelasTotais() {
        return parcelasTotais;
    }

    public void setParcelasTotais(Integer parcelasTotais) {
        this.parcelasTotais = parcelasTotais;
    }

    public Integer getParcelasRestantes() {
        return parcelasRestantes;
    }

    public void setParcelasRestantes(Integer parcelasRestantes) {
        this.parcelasRestantes = parcelasRestantes;
    }

    public Integer getDiaVencimento() {
        return diaVencimento;
    }

    public void setDiaVencimento(Integer diaVencimento) {
        this.diaVencimento = diaVencimento;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }
}
