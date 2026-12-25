package br.com.assistente.domain.vo;

import java.math.BigDecimal;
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
        List<FonteCategoria> fontesSaida
) {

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
}
