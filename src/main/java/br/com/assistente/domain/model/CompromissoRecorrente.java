package br.com.assistente.domain.model;

import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public class CompromissoRecorrente {
    private Long id;
    private Long usuarioId;
    private String descricao;
    private String categoria;
    private BigDecimal valor;
    private TipoFluxo tipoFluxo;
    private TipoRecorrencia tipoRecorrencia;
    private Integer parcelasTotais;
    private Integer parcelasRestantes;
    private Integer diaVencimento;
    private boolean ativo;
    private LocalDate dataInicio;

    public CompromissoRecorrente(Long id, Long usuarioId, String descricao, BigDecimal valor,
                                 TipoFluxo tipoFluxo, TipoRecorrencia tipoRecorrencia,
                                 Integer parcelasTotais, Integer parcelasRestantes,
                                 Integer diaVencimento, boolean ativo, LocalDate dataInicio) {
        this(id, usuarioId, descricao, null, valor, tipoFluxo, tipoRecorrencia,
                parcelasTotais, parcelasRestantes, diaVencimento, ativo, dataInicio);
    }

    public CompromissoRecorrente(Long id, Long usuarioId, String descricao, String categoria, BigDecimal valor,
                                 TipoFluxo tipoFluxo, TipoRecorrencia tipoRecorrencia,
                                 Integer parcelasTotais, Integer parcelasRestantes,
                                 Integer diaVencimento, boolean ativo, LocalDate dataInicio) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.descricao = descricao;
        this.categoria = (categoria == null || categoria.isBlank()) ? null : categoria.trim();
        this.valor = valor;
        this.tipoFluxo = tipoFluxo;
        this.tipoRecorrencia = tipoRecorrencia;
        this.parcelasTotais = parcelasTotais;
        this.parcelasRestantes = parcelasRestantes;
        this.diaVencimento = diaVencimento;
        this.ativo = ativo;
        this.dataInicio = dataInicio;
    }

    public LocalDate vencimentoNoMes(YearMonth mes) {
        int diaEfetivo = (diaVencimento != null && diaVencimento >= 1) ? diaVencimento : 1;
        return mes.atDay(Math.min(diaEfetivo, mes.lengthOfMonth()));
    }

    public boolean estaPendenteNoMes(LocalDate hoje) {
        if (!ativo || valor == null) {
            return false;
        }
        if (hoje == null) {
            return true;
        }
        LocalDate vencimento = vencimentoNoMes(YearMonth.from(hoje));
        return vencimento.isAfter(hoje);
    }

    public void decrementarParcelas(int quantidadeMeses) {
        if (tipoRecorrencia == TipoRecorrencia.PARCELADO && parcelasRestantes != null && quantidadeMeses > 0) {
            if (parcelasRestantes > quantidadeMeses) {
                parcelasRestantes -= quantidadeMeses;
            } else {
                parcelasRestantes = 0;
                ativo = false;
            }
        }
    }

    public void decrementarParcela() {
        decrementarParcelas(1);
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public TipoFluxo getTipoFluxo() {
        return tipoFluxo;
    }

    public TipoRecorrencia getTipoRecorrencia() {
        return tipoRecorrencia;
    }

    public Integer getParcelasTotais() {
        return parcelasTotais;
    }

    public Integer getParcelasRestantes() {
        return parcelasRestantes;
    }

    public Integer getDiaVencimento() {
        return diaVencimento;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void desativar() {
        this.ativo = false;
    }
}
