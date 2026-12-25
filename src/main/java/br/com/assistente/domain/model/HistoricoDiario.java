package br.com.assistente.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class HistoricoDiario {
    private Long id;
    private Long usuarioId;
    private LocalDate dataReferencia;
    private BigDecimal cotaInicial;
    private BigDecimal saldoGastoDia;
    private BigDecimal saldoGanhoDia;
    private BigDecimal saldoTotalFechamento;

    public HistoricoDiario(Long id, Long usuarioId, LocalDate dataReferencia,
                           BigDecimal cotaInicial, BigDecimal saldoGastoDia,
                           BigDecimal saldoGanhoDia, BigDecimal saldoTotalFechamento) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.dataReferencia = dataReferencia;
        this.cotaInicial = scaleOrZero(cotaInicial);
        this.saldoGastoDia = scaleOrZero(saldoGastoDia);
        this.saldoGanhoDia = scaleOrZero(saldoGanhoDia);
        this.saldoTotalFechamento = scaleOrZero(saldoTotalFechamento);
    }

    private static BigDecimal scaleOrZero(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getSaldoDiarioFinal() {
        return cotaInicial.subtract(saldoGastoDia).add(saldoGanhoDia).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isEstourouCota() {
        return getSaldoDiarioFinal().compareTo(BigDecimal.ZERO) < 0;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public BigDecimal getCotaInicial() {
        return cotaInicial;
    }

    public BigDecimal getSaldoGastoDia() {
        return saldoGastoDia;
    }

    public BigDecimal getSaldoGanhoDia() {
        return saldoGanhoDia;
    }

    public BigDecimal getSaldoTotalFechamento() {
        return saldoTotalFechamento;
    }
}
