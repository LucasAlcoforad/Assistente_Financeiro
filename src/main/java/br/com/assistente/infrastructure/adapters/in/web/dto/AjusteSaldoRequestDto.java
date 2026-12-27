package br.com.assistente.infrastructure.adapters.in.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AjusteSaldoRequestDto(
        @NotNull(message = "Novo saldo total é obrigatório.")
        BigDecimal novoSaldoTotal,

        @Size(max = 255, message = "Motivo deve ter no máximo 255 caracteres.")
        String motivo
) {
}
