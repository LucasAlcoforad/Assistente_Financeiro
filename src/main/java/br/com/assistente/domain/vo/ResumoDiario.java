package br.com.assistente.domain.vo;

import java.math.BigDecimal;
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
        LocalDate dataReferencia
) {
}
