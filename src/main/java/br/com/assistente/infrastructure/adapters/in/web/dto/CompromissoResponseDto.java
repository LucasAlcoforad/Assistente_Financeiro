package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;

public record CompromissoResponseDto(
        Long id,
        Long usuarioId,
        String descricao,
        String categoria,
        BigDecimal valor,
        TipoFluxo tipoFluxo,
        TipoRecorrencia tipoRecorrencia,
        Integer parcelasTotais,
        Integer parcelasRestantes,
        Integer diaVencimento,
        boolean ativo,
        LocalDate dataInicio,
        BigDecimal valorTotalRestante,
        Integer parcelaAtual,
        LocalDate dataTerminoPrevista,
        boolean liquidadoNoMesAtual
) {
    public static CompromissoResponseDto fromDomain(CompromissoRecorrente compromisso) {
        if (compromisso == null) {
            return null;
        }
        LocalDate hoje = LocalDate.now(FusoHorario.BRASILIA);
        BigDecimal valorFormatado = compromisso.getValor() != null
                ? compromisso.getValor().setScale(2, RoundingMode.HALF_UP)
                : null;

        boolean pendenteMes = compromisso.estaPendenteNoMes(hoje);
        boolean liquidadoMes = compromisso.isAtivo() && !pendenteMes;

        BigDecimal valorTotalRestante = null;
        Integer parcelaAtual = null;
        LocalDate dataTerminoPrevista = null;

        if (compromisso.getTipoRecorrencia() == TipoRecorrencia.PARCELADO
                && compromisso.getParcelasTotais() != null
                && compromisso.getParcelasRestantes() != null) {
            int restantes = compromisso.getParcelasRestantes();
            int totais = compromisso.getParcelasTotais();
            if (valorFormatado != null) {
                valorTotalRestante = valorFormatado.multiply(BigDecimal.valueOf(restantes))
                        .setScale(2, RoundingMode.HALF_UP);
            }
            int pagas = Math.max(0, totais - restantes);
            parcelaAtual = restantes == 0 ? totais : Math.min(totais, pagas + 1);
            if (restantes > 0) {
                YearMonth mesAtual = YearMonth.from(hoje);
                int mesesAdicionais = pendenteMes ? (restantes - 1) : restantes;
                dataTerminoPrevista = compromisso.vencimentoNoMes(mesAtual.plusMonths(mesesAdicionais));
            }
        }

        return new CompromissoResponseDto(
                compromisso.getId(),
                compromisso.getUsuarioId(),
                compromisso.getDescricao(),
                compromisso.getCategoria(),
                valorFormatado,
                compromisso.getTipoFluxo(),
                compromisso.getTipoRecorrencia(),
                compromisso.getParcelasTotais(),
                compromisso.getParcelasRestantes(),
                compromisso.getDiaVencimento(),
                compromisso.isAtivo(),
                compromisso.getDataInicio(),
                valorTotalRestante,
                parcelaAtual,
                dataTerminoPrevista,
                liquidadoMes
        );
    }
}
