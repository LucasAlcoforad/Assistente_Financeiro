package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AtualizarCompromissoRequestDto(
        @NotBlank(message = "Descrição é obrigatória.")
        @Size(max = 255, message = "Descrição deve ter no máximo 255 caracteres.")
        String descricao,

        @Size(max = 100, message = "Categoria deve ter no máximo 100 caracteres.")
        String categoria,

        @NotNull(message = "Valor é obrigatório.")
        @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero.")
        BigDecimal valor,

        @NotNull(message = "Tipo de fluxo é obrigatório.")
        TipoFluxo tipoFluxo,

        @NotNull(message = "Tipo de recorrência é obrigatório.")
        TipoRecorrencia tipoRecorrencia,

        Integer parcelasTotais,

        @Min(value = 0, message = "Parcelas restantes não pode ser negativo.")
        Integer parcelasRestantes,

        @Min(value = 1, message = "Dia de vencimento deve ser no mínimo 1.")
        @Max(value = 31, message = "Dia de vencimento deve ser no máximo 31.")
        Integer diaVencimento
) {
}
