package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.vo.AnalisePeriodo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnalisePeriodoResponseDto(
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal totalEntradas,
        BigDecimal totalSaidas,
        BigDecimal fluxoLiquidoPeriodo,
        int totalDiasPrejuizo,
        BigDecimal entradasMensais,
        BigDecimal entradasDiarias,
        BigDecimal saidasMensais,
        BigDecimal saidasDiarias,
        List<ResumoMensalDto> resumoMensal,
        List<DiaAnaliseDto> dias,
        List<FonteCategoriaDto> fontesEntrada,
        List<FonteCategoriaDto> fontesSaida
) {
    public record ResumoMensalDto(
            String mes,
            BigDecimal entradas,
            BigDecimal saidas,
            BigDecimal fluxoLiquido
    ) {
    }

    public record DiaAnaliseDto(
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

    public record FonteCategoriaDto(
            String categoria,
            BigDecimal total,
            int quantidade,
            BigDecimal percentual
    ) {
    }

    public static AnalisePeriodoResponseDto fromDomain(AnalisePeriodo analise) {
        return new AnalisePeriodoResponseDto(
                analise.dataInicio(),
                analise.dataFim(),
                analise.totalEntradas(),
                analise.totalSaidas(),
                analise.fluxoLiquidoPeriodo(),
                analise.totalDiasPrejuizo(),
                analise.entradasMensais(),
                analise.entradasDiarias(),
                analise.saidasMensais(),
                analise.saidasDiarias(),
                analise.resumoMensal().stream().map(m -> new ResumoMensalDto(
                        m.mes(), m.entradas(), m.saidas(), m.fluxoLiquido()
                )).toList(),
                analise.dias().stream().map(d -> new DiaAnaliseDto(
                        d.data(), d.entradas(), d.saidas(), d.fluxoLiquido(),
                        d.cotaInicial(), d.gastoDiario(), d.ganhoDiario(),
                        d.saldoDiarioFinal(), d.saldoTotalFechamento(), d.estourouCota()
                )).toList(),
                analise.fontesEntrada().stream().map(f -> new FonteCategoriaDto(
                        f.categoria(), f.total(), f.quantidade(), f.percentual()
                )).toList(),
                analise.fontesSaida().stream().map(f -> new FonteCategoriaDto(
                        f.categoria(), f.total(), f.quantidade(), f.percentual()
                )).toList()
        );
    }
}
