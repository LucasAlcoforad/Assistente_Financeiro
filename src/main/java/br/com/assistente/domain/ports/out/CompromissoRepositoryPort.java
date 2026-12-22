package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.CompromissoRecorrente;

import java.util.List;
import java.util.Optional;

public interface CompromissoRepositoryPort {
    List<CompromissoRecorrente> listarAtivosPorUsuario(Long usuarioId);
    Optional<CompromissoRecorrente> findByIdAndUsuarioId(Long id, Long usuarioId);
    CompromissoRecorrente save(CompromissoRecorrente compromisso);
}
