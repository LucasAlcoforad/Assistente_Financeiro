package br.com.assistente.domain.vo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public record AnalisePeriodo(
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal totalEntradas,
        BigDecimal totalSaidas,
        BigDecimal fluxoLiquidoPeriodo,
        int totalDiasPrejuizo,
        List<DiaAnalise> dias,
        List<FonteCategoria> fontesEntrada,
        List<FonteCategoria> fontesSaida,
        BigDecimal entradasMensais,
        BigDecimal entradasDiarias,
        BigDecimal saidasMensais,
        BigDecimal saidasDiarias,
        List<ResumoMensal> resumoMensal
) {
    public AnalisePeriodo(
            LocalDate dataInicio,
            LocalDate dataFim,
            BigDecimal totalEntradas,
            BigDecimal totalSaidas,
            BigDecimal fluxoLiquidoPeriodo,
            int totalDiasPrejuizo,
            List<DiaAnalise> dias,
            List<FonteCategoria> fontesEntrada,
            List<FonteCategoria> fontesSaida
    ) {
        this(
                dataInicio, dataFim, totalEntradas, totalSaidas, fluxoLiquidoPeriodo,
                totalDiasPrejuizo, dias, fontesEntrada, fontesSaida,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                List.of()
        );
    }

    public record DiaAnalise(
            LocalDate data,
            BigDecimal entradas,
            BigDecimal saidas,
            BigDecimal fluxoLiquido,
            BigDecimal cotaInicial,
            BigDecimal gastoDiario,
            BigDecimal ganhoDiario,
            BigDecimal saldoDiarioFinal,
            BigDecimal saldoTotalFechamento,
            boolean estourouCota
    ) {
    }

    public record FonteCategoria(
            String categoria,
            BigDecimal total,
            int quantidade,
            BigDecimal percentual
    ) {
    }

    public record ResumoMensal(
            String mes,
            BigDecimal entradas,
            BigDecimal saidas,
            BigDecimal fluxoLiquido
    ) {
    }
}
