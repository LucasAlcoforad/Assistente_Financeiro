package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.exception.CompromissoNaoEncontradoException;
import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioJaCadastradoException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import io.grpc.Status;
import net.devh.boot.grpc.server.advice.GrpcAdvice;
import net.devh.boot.grpc.server.advice.GrpcExceptionHandler;

@GrpcAdvice
public class GrpcExceptionAdvice {

    @GrpcExceptionHandler(UsuarioNaoEncontradoException.class)
    public Status handleUsuarioNaoEncontrado(UsuarioNaoEncontradoException ex) {
        return Status.NOT_FOUND.withDescription(ex.getMessage());
    }

    @GrpcExceptionHandler(RecursoNaoEncontradoException.class)
    public Status handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        return Status.NOT_FOUND.withDescription(ex.getMessage());
    }

    @GrpcExceptionHandler(CompromissoNaoEncontradoException.class)
    public Status handleCompromissoNaoEncontrado(CompromissoNaoEncontradoException ex) {
        return Status.NOT_FOUND.withDescription(ex.getMessage());
    }

    @GrpcExceptionHandler(UsuarioJaCadastradoException.class)
    public Status handleUsuarioJaCadastrado(UsuarioJaCadastradoException ex) {
        return Status.ALREADY_EXISTS.withDescription(ex.getMessage());
    }

    @GrpcExceptionHandler(RegraNegocioException.class)
    public Status handleRegraNegocio(RegraNegocioException ex) {
        return Status.INVALID_ARGUMENT.withDescription(ex.getMessage());
    }

    @GrpcExceptionHandler(IllegalArgumentException.class)
    public Status handleIllegalArgument(IllegalArgumentException ex) {
        return Status.INVALID_ARGUMENT.withDescription(ex.getMessage());
    }
}
