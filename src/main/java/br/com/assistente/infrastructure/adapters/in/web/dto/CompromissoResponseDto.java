package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;

import java.math.BigDecimal;
import java.time.LocalDate;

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
        LocalDate dataInicio
) {
    public static CompromissoResponseDto fromDomain(CompromissoRecorrente compromisso) {
        if (compromisso == null) {
            return null;
        }
        return new CompromissoResponseDto(
                compromisso.getId(),
                compromisso.getUsuarioId(),
                compromisso.getDescricao(),
                compromisso.getCategoria(),
                compromisso.getValor(),
                compromisso.getTipoFluxo(),
                compromisso.getTipoRecorrencia(),
                compromisso.getParcelasTotais(),
                compromisso.getParcelasRestantes(),
                compromisso.getDiaVencimento(),
                compromisso.isAtivo(),
                compromisso.getDataInicio()
        );
    }
}
