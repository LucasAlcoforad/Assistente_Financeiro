package br.com.assistente.infrastructure.adapters.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponseDto(
        String code,
        String erro,
        List<FieldErrorDto> fieldErrors
) {
    public ErrorResponseDto(String code, String erro) {
        this(code, erro, List.of());
    }

    public record FieldErrorDto(String campo, String mensagem) {
    }
}
