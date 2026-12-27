package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.ResumoDiario;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
        LocalDate dataReferencia,
        BigDecimal totalProvisionadoSaidas,
        BigDecimal receitasPrevistasMes,
        BigDecimal saldoProjetadoFimMes,
        BigDecimal deficitMensal,
        String moeda,
        String fusoHorario
) {
    public static ResumoDiarioResponseDto fromDomain(ResumoDiario resumo) {
        if (resumo == null) {
            return null;
        }
        BigDecimal deficitMensal = resumo.saldoLivre() != null && resumo.saldoLivre().compareTo(BigDecimal.ZERO) < 0
                ? resumo.saldoLivre().abs().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return new ResumoDiarioResponseDto(
                resumo.idTelegram(),
                resumo.saldoTotal(),
                resumo.saldoLivre(),
                resumo.cotaDiariaBase(),
                resumo.saldoDiarioRestanteHoje(),
                resumo.totalGastoHoje(),
                resumo.totalGanhoHoje(),
                resumo.diasRestantesMes(),
                resumo.dataReferencia(),
                resumo.totalProvisionadoSaidas(),
                resumo.receitasPrevistasMes(),
                resumo.saldoProjetadoFimMes(),
                deficitMensal,
                "BRL",
                FusoHorario.BRASILIA.getId()
        );
    }
}
