package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.Usuario;

import java.util.Optional;

public interface UsuarioRepositoryPort {
    Optional<Usuario> findByIdTelegram(Long idTelegram);
    Usuario save(Usuario usuario);
}
