package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.vo.ResumoDiario;

import java.time.LocalDate;

public interface ObterResumoDiarioUseCase {
    ResumoDiario executar(Long idTelegram, LocalDate dataAtual);
}
