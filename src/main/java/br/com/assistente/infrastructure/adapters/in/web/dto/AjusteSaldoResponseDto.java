package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.ResultadoAjusteSaldo;

public record AjusteSaldoResponseDto(
        UsuarioResponseDto usuario,
        LancamentoResponseDto lancamentoAjuste
) {
    public static AjusteSaldoResponseDto fromDomain(ResultadoAjusteSaldo resultado) {
        if (resultado == null) {
            return null;
        }
        return new AjusteSaldoResponseDto(
                UsuarioResponseDto.fromDomain(resultado.usuario()),
                LancamentoResponseDto.fromDomain(resultado.lancamentoAjuste())
        );
    }
}
