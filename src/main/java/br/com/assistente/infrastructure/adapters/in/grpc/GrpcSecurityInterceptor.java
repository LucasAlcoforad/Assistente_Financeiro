package br.com.assistente.infrastructure.adapters.in.grpc;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.springframework.beans.factory.annotation.Value;

@GrpcGlobalServerInterceptor
public class GrpcSecurityInterceptor implements ServerInterceptor {

    public static final Metadata.Key<String> SERVICE_TOKEN_KEY =
            Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> TELEGRAM_ID_KEY =
            Metadata.Key.of("x-telegram-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> IDEMPOTENCY_KEY =
            Metadata.Key.of("x-idempotency-key", Metadata.ASCII_STRING_MARSHALLER);
    public static final Context.Key<Long> TELEGRAM_ID_CTX_KEY = Context.key("telegramId");
    public static final Context.Key<String> IDEMPOTENCY_KEY_CTX_KEY = Context.key("idempotencyKey");

    private final String expectedToken;

    public GrpcSecurityInterceptor(@Value("${assistente.service.token}") String expectedToken) {
        this.expectedToken = expectedToken;
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {
        String fullMethodName = call.getMethodDescriptor().getFullMethodName();
        if (fullMethodName.startsWith("grpc.reflection.") || fullMethodName.startsWith("grpc.health.")) {
            return next.startCall(call, headers);
        }

        String serviceToken = headers.get(SERVICE_TOKEN_KEY);
        if (serviceToken == null || !serviceToken.equals(expectedToken)) {
            call.close(
                    Status.UNAUTHENTICATED.withDescription("Token de serviço inválido ou não fornecido."),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {
            };
        }

        String telegramIdRaw = headers.get(TELEGRAM_ID_KEY);
        if (telegramIdRaw == null || telegramIdRaw.isBlank()) {
            call.close(
                    Status.INVALID_ARGUMENT.withDescription("Metadata x-telegram-id é obrigatório."),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {
            };
        }

        long telegramId;
        try {
            telegramId = Long.parseLong(telegramIdRaw.trim());
        } catch (NumberFormatException e) {
            call.close(
                    Status.INVALID_ARGUMENT.withDescription("Metadata x-telegram-id deve ser um número válido."),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {
            };
        }

        if (telegramId <= 0) {
            call.close(
                    Status.INVALID_ARGUMENT.withDescription("Metadata x-telegram-id deve ser um número positivo."),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {
            };
        }

        String idempotencyKey = headers.get(IDEMPOTENCY_KEY);
        Context context = Context.current()
                .withValue(TELEGRAM_ID_CTX_KEY, telegramId)
                .withValue(IDEMPOTENCY_KEY_CTX_KEY, idempotencyKey != null ? idempotencyKey.trim() : null);
        return Contexts.interceptCall(context, call, headers, next);
    }
}
