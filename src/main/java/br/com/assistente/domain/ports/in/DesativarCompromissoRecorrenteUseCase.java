package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.CompromissoRecorrente;

public interface DesativarCompromissoRecorrenteUseCase {
    CompromissoRecorrente executar(Long idTelegram, Long compromissoId);
}
