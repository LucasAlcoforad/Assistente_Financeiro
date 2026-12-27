package br.com.assistente.domain.vo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public record ResumoDiario(
        Long idTelegram,
        BigDecimal saldoTotal,
        BigDecimal saldoLivre,
        BigDecimal cotaDiariaBase,
        BigDecimal saldoDiarioRestanteHoje,
        BigDecimal totalGastoHoje,
        BigDecimal totalGanhoHoje,
        int diasRestantesMes,
        LocalDate dataReferencia,
        BigDecimal totalProvisionadoSaidas,
        BigDecimal receitasPrevistasMes,
        BigDecimal saldoProjetadoFimMes
) {
    public ResumoDiario(
            Long idTelegram,
            BigDecimal saldoTotal,
            BigDecimal saldoLivre,
            BigDecimal cotaDiariaBase,
            BigDecimal saldoDiarioRestanteHoje,
            BigDecimal totalGastoHoje,
            BigDecimal totalGanhoHoje,
            int diasRestantesMes,
            LocalDate dataReferencia
    ) {
        this(
                idTelegram,
                saldoTotal,
                saldoLivre,
                cotaDiariaBase,
                saldoDiarioRestanteHoje,
                totalGastoHoje,
                totalGanhoHoje,
                diasRestantesMes,
                dataReferencia,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                saldoLivre != null ? saldoLivre : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        );
    }
}
