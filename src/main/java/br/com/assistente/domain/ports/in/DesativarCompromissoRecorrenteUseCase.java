package br.com.assistente.domain.ports.in;

public interface DesativarCompromissoRecorrenteUseCase {
    void executar(Long idTelegram, Long idCompromisso);
}
