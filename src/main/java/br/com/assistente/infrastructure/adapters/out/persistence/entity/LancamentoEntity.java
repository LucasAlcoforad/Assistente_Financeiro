package br.com.assistente.infrastructure.adapters.out.persistence.entity;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "TB_LANCAMENTO")
public class LancamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lancamento")
    private Long id;

    @Column(name = "id_usuario", nullable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_fluxo", nullable = false, length = 20)
    private TipoFluxo tipoFluxo;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequencia", nullable = false, length = 20)
    private Frequencia frequencia;

    @Column(name = "valor", nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "descricao")
    private String descricao;

    @Column(name = "categoria", length = 100)
    private String categoria;

    @Column(name = "data_lancamento", nullable = false)
    private LocalDateTime dataLancamento;

    @Column(name = "id_compromisso_origem")
    private Long idCompromissoOrigem;

    public LancamentoEntity() {
    }

    public static LancamentoEntity fromDomain(Lancamento lancamento) {
        LancamentoEntity entity = new LancamentoEntity();
        entity.id = lancamento.getId();
        entity.usuarioId = lancamento.getUsuarioId();
        entity.tipoFluxo = lancamento.getTipoFluxo();
        entity.frequencia = lancamento.getFrequencia();
        entity.valor = lancamento.getValor();
        entity.descricao = lancamento.getDescricao();
        entity.categoria = lancamento.getCategoria();
        entity.dataLancamento = lancamento.getDataLancamento();
        entity.idCompromissoOrigem = lancamento.getIdCompromissoOrigem();
        return entity;
    }

    public void updateFromDomain(Lancamento lancamento) {
        this.usuarioId = lancamento.getUsuarioId();
        this.tipoFluxo = lancamento.getTipoFluxo();
        this.frequencia = lancamento.getFrequencia();
        this.valor = lancamento.getValor();
        this.descricao = lancamento.getDescricao();
        this.categoria = lancamento.getCategoria();
        this.dataLancamento = lancamento.getDataLancamento();
        this.idCompromissoOrigem = lancamento.getIdCompromissoOrigem();
    }

    public Lancamento toDomain() {
        return new Lancamento(
                this.id,
                this.usuarioId,
                this.tipoFluxo,
                this.frequencia,
                this.valor,
                this.descricao,
                this.categoria,
                this.dataLancamento,
                this.idCompromissoOrigem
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

    public TipoFluxo getTipoFluxo() {
        return tipoFluxo;
    }

    public void setTipoFluxo(TipoFluxo tipoFluxo) {
        this.tipoFluxo = tipoFluxo;
    }

    public Frequencia getFrequencia() {
        return frequencia;
    }

    public void setFrequencia(Frequencia frequencia) {
        this.frequencia = frequencia;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public LocalDateTime getDataLancamento() {
        return dataLancamento;
    }

    public void setDataLancamento(LocalDateTime dataLancamento) {
        this.dataLancamento = dataLancamento;
    }

    public Long getIdCompromissoOrigem() {
        return idCompromissoOrigem;
    }

    public void setIdCompromissoOrigem(Long idCompromissoOrigem) {
        this.idCompromissoOrigem = idCompromissoOrigem;
    }
}
