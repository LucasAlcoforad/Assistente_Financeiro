package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.vo.ResumoDiario;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumoDiarioResponseDto(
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
    public static ResumoDiarioResponseDto fromDomain(ResumoDiario resumo) {
        if (resumo == null) {
            return null;
        }
        return new ResumoDiarioResponseDto(
                resumo.idTelegram(),
                resumo.saldoTotal(),
                resumo.saldoLivre(),
                resumo.cotaDiariaBase(),
                resumo.saldoDiarioRestanteHoje(),
                resumo.totalGastoHoje(),
                resumo.totalGanhoHoje(),
                resumo.diasRestantesMes(),
                resumo.dataReferencia()
        );
    }
}
