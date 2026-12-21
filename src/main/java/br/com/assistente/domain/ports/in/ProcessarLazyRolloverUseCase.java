package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Usuario;

import java.time.LocalDate;

public interface ProcessarLazyRolloverUseCase {
    Usuario executar(Long idTelegram, LocalDate dataAtual);
}
