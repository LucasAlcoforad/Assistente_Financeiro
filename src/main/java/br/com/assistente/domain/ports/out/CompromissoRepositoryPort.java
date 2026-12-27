package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.CompromissoRecorrente;

import java.util.List;
import java.util.Optional;

public interface CompromissoRepositoryPort {
    List<CompromissoRecorrente> listarAtivosPorUsuario(Long usuarioId);

    default List<CompromissoRecorrente> listarTodosPorUsuario(Long usuarioId) {
        return listarAtivosPorUsuario(usuarioId);
    }

    Optional<CompromissoRecorrente> findById(Long id);

    CompromissoRecorrente save(CompromissoRecorrente compromisso);
}
