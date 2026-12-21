package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Usuario;

import java.math.BigDecimal;

public interface RegistrarUsuarioUseCase {

    Usuario executar(RegistrarUsuarioCommand command);

    record RegistrarUsuarioCommand(
            Long idTelegram,
            String nome,
            BigDecimal saldoTotal
    ) {
    }
}
