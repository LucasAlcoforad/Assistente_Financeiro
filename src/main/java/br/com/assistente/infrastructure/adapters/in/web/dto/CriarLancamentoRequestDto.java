package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CriarLancamentoRequestDto(
        @NotNull(message = "Valor é obrigatório.")
        @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero.")
        BigDecimal valor,

        @NotNull(message = "Tipo de fluxo é obrigatório.")
        TipoFluxo tipoFluxo,

        @NotNull(message = "Frequência é obrigatória.")
        Frequencia frequencia,

        @Size(max = 255, message = "Descrição deve ter no máximo 255 caracteres.")
        String descricao,

        @Size(max = 100, message = "Categoria deve ter no máximo 100 caracteres.")
        String categoria,

        Long idCompromissoOrigem
) {
}
