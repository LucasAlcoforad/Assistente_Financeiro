package br.com.assistente.domain.ports.in;

public interface ExcluirLancamentoUseCase {
    void executar(Long idTelegram, Long idLancamento);
}
