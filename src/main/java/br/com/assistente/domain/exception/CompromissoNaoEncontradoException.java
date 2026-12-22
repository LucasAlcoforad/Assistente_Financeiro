package br.com.assistente.domain.exception;

public class CompromissoNaoEncontradoException extends RuntimeException {
    public CompromissoNaoEncontradoException(Long id) {
        super("Compromisso não encontrado para o ID: " + id);
    }
}
