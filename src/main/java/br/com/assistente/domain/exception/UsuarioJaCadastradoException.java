package br.com.assistente.domain.exception;

public class UsuarioJaCadastradoException extends RuntimeException {
    public UsuarioJaCadastradoException(Long idTelegram) {
        super("Usuário já cadastrado para o ID Telegram: " + idTelegram
                + ". Utilize PATCH /api/v1/usuarios/me para atualizar o perfil ou POST /api/v1/usuarios/me/ajuste-saldo para ajustar o saldo.");
    }
}
