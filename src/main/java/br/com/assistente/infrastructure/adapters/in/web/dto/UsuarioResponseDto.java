package br.com.assistente.infrastructure.adapters.in.web.dto;

import br.com.assistente.domain.model.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UsuarioResponseDto(
        Long id,
        Long idTelegram,
        String nome,
        BigDecimal saldoTotal,
        LocalDate dataReferencia,
        BigDecimal totalGastoHoje,
        BigDecimal totalGanhoHoje
) {
    public static UsuarioResponseDto fromDomain(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return new UsuarioResponseDto(
                usuario.getId(),
                usuario.getIdTelegram(),
                usuario.getNome(),
                usuario.getSaldoTotal(),
                usuario.getDataReferencia(),
                usuario.getTotalGastoHoje(),
                usuario.getTotalGanhoHoje()
        );
    }
}
