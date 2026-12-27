package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.exception.CompromissoNaoEncontradoException;
import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioJaCadastradoException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto.FieldErrorDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UsuarioNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDto> handleUsuarioNaoEncontrado(UsuarioNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponseDto("USUARIO_NAO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDto> handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponseDto("RECURSO_NAO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(CompromissoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDto> handleCompromissoNaoEncontrado(CompromissoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponseDto("COMPROMISSO_NAO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(UsuarioJaCadastradoException.class)
    public ResponseEntity<ErrorResponseDto> handleUsuarioJaCadastrado(UsuarioJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponseDto("USUARIO_JA_CADASTRADO", ex.getMessage()));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErrorResponseDto> handleRegraNegocio(RegraNegocioException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDto("REGRA_DE_NEGOCIO", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorDto> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new FieldErrorDto(
                        err.getField(),
                        err.getDefaultMessage() != null ? err.getDefaultMessage() : err.getField() + " inválido."
                ))
                .toList();
        String mensagem = fieldErrors.isEmpty() ? "Dados da requisição inválidos." : fieldErrors.get(0).mensagem();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDto("VALIDACAO_INVALIDA", mensagem, fieldErrors));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String nome = ex.getName();
        String valor = ex.getValue() != null ? String.valueOf(ex.getValue()) : "null";
        String mensagem = "Parâmetro '" + nome + "' possui valor inválido: '" + valor + "'.";
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDto("PARAMETRO_INVALIDO", mensagem, List.of(new FieldErrorDto(nome, mensagem))));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponseDto> handleMissingHeader(MissingRequestHeaderException ex) {
        String mensagem = "Header obrigatório ausente: " + ex.getHeaderName();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDto("HEADER_OBRIGATORIO", mensagem));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDto("PAYLOAD_MALFORMADO", "Corpo da requisição ausente ou malformado."));
    }
}
