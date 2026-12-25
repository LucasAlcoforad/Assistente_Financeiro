package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.vo.AnalisePeriodo;

import java.time.LocalDate;

public interface ObterAnalisePeriodoUseCase {
    AnalisePeriodo executar(Long idTelegram, LocalDate dataInicio, LocalDate dataFim, LocalDate dataAtual);
}
