package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LancamentoResponseDto(
        Long id,
        Long usuarioId,
        TipoFluxo tipoFluxo,
        Frequencia frequencia,
        BigDecimal valor,
        String descricao,
        String categoria,
        LocalDateTime dataLancamento,
        Long idCompromissoOrigem
) {
    public static LancamentoResponseDto fromDomain(Lancamento lancamento) {
        if (lancamento == null) {
            return null;
        }
        return new LancamentoResponseDto(
                lancamento.getId(),
                lancamento.getUsuarioId(),
                lancamento.getTipoFluxo(),
                lancamento.getFrequencia(),
                lancamento.getValor(),
                lancamento.getDescricao(),
                lancamento.getCategoria(),
                lancamento.getDataLancamento(),
                lancamento.getIdCompromissoOrigem()
        );
    }
}
