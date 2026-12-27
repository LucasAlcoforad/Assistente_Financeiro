package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

public record LancamentoResponseDto(
        Long id,
        Long usuarioId,
        TipoFluxo tipoFluxo,
        Frequencia frequencia,
        BigDecimal valor,
        String descricao,
        String categoria,
        OffsetDateTime dataLancamento,
        Long idCompromissoOrigem
) {
    public static LancamentoResponseDto fromDomain(Lancamento lancamento) {
        if (lancamento == null) {
            return null;
        }
        BigDecimal valorFormatado = lancamento.getValor() != null
                ? lancamento.getValor().setScale(2, RoundingMode.HALF_UP)
                : null;
        OffsetDateTime dataComOffset = lancamento.getDataLancamento() != null
                ? lancamento.getDataLancamento().atZone(FusoHorario.BRASILIA).toOffsetDateTime()
                : null;
        return new LancamentoResponseDto(
                lancamento.getId(),
                lancamento.getUsuarioId(),
                lancamento.getTipoFluxo(),
                lancamento.getFrequencia(),
                valorFormatado,
                lancamento.getDescricao(),
                lancamento.getCategoria(),
                dataComOffset,
                lancamento.getIdCompromissoOrigem()
        );
    }
}
