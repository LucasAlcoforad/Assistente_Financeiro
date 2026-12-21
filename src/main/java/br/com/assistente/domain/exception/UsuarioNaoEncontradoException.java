package br.com.assistente.domain.exception;

public class UsuarioNaoEncontradoException extends RuntimeException {
    public UsuarioNaoEncontradoException(String message) {
        super(message);
    }

    public UsuarioNaoEncontradoException(Long idTelegram) {
        super("Usuário não encontrado para o ID Telegram: " + idTelegram);
    }
}
