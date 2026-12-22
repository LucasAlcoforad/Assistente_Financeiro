package br.com.assistente.infrastructure.adapters.in.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AtualizarCompromissoRequestDto(
        @Size(max = 255, message = "Descrição deve ter no máximo 255 caracteres.")
        String descricao,

        @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero.")
        BigDecimal valor,

        @Min(value = 1, message = "Dia de vencimento deve ser no mínimo 1.")
        @Max(value = 31, message = "Dia de vencimento deve ser no máximo 31.")
        Integer diaVencimento,

        @Min(value = 1, message = "Parcelas restantes deve ser no mínimo 1.")
        Integer parcelasRestantes
) {
}
