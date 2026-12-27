package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Usuario;

public interface AtualizarPerfilUsuarioUseCase {

    Usuario executar(AtualizarPerfilCommand command);

    record AtualizarPerfilCommand(Long idTelegram, String nome) {
    }
}
