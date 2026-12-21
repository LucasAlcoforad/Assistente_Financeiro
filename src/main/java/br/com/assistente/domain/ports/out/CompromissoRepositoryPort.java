package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.CompromissoRecorrente;

import java.util.List;

public interface CompromissoRepositoryPort {
    List<CompromissoRecorrente> listarAtivosPorUsuario(Long usuarioId);
    CompromissoRecorrente save(CompromissoRecorrente compromisso);
}
