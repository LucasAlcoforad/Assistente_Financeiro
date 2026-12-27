package br.com.assistente.infrastructure.adapters.in.grpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.MessageLite;
import com.google.protobuf.Parser;
import io.grpc.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.function.Supplier;

@Component
public class GrpcIdempotencyService {

    private static final Logger LOG = LoggerFactory.getLogger(GrpcIdempotencyService.class);
    private static final String KEY_PREFIX = "idempotency:grpc:";
    private static final int MAX_KEY_LENGTH = 128;
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);
    private static final Duration RESPONSE_TTL = Duration.ofHours(24);

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final ObjectMapper objectMapper;

    public GrpcIdempotencyService(ObjectProvider<StringRedisTemplate> redisTemplateProvider,
                                  ObjectMapper objectMapper) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.objectMapper = objectMapper;
    }

    public <RespT extends MessageLite> RespT executar(Long idTelegram,
                                                      String methodName,
                                                      String idempotencyKey,
                                                      MessageLite request,
                                                      Parser<RespT> responseParser,
                                                      Supplier<RespT> action) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return action.get();
        }
        String key = idempotencyKey.trim();
        if (key.length() > MAX_KEY_LENGTH) {
            throw Status.INVALID_ARGUMENT
                    .withDescription("Metadata x-idempotency-key deve ter no máximo " + MAX_KEY_LENGTH + " caracteres.")
                    .asRuntimeException();
        }

        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            return action.get();
        }

        String redisKey = KEY_PREFIX + idTelegram + ":" + methodName + ":" + key;
        String requestHash = sha256Hex(request.toByteArray());

        Boolean acquired;
        try {
            String processingPayload = objectMapper.writeValueAsString(
                    new GrpcIdempotencyRecord("PROCESSING", requestHash, null)
            );
            acquired = redisTemplate.opsForValue().setIfAbsent(redisKey, processingPayload, LOCK_TTL);
        } catch (Exception e) {
            LOG.warn("Falha ao consultar Redis para idempotência gRPC (seguindo sem lock): {}", e.getMessage());
            return action.get();
        }

        if (Boolean.FALSE.equals(acquired)) {
            return handleExistingRecord(redisTemplate, redisKey, requestHash, responseParser);
        }

        boolean completed = false;
        try {
            RespT response = action.get();
            String encoded = Base64.getEncoder().encodeToString(response.toByteArray());
            try {
                String completedPayload = objectMapper.writeValueAsString(
                        new GrpcIdempotencyRecord("COMPLETED", requestHash, encoded)
                );
                redisTemplate.opsForValue().set(redisKey, completedPayload, RESPONSE_TTL);
                completed = true;
            } catch (Exception e) {
                LOG.warn("Falha ao persistir resposta de idempotência gRPC no Redis: {}", e.getMessage());
            }
            return response;
        } finally {
            if (!completed) {
                try {
                    redisTemplate.delete(redisKey);
                } catch (Exception e) {
                    LOG.warn("Falha ao limpar lock de idempotência gRPC no Redis: {}", e.getMessage());
                }
            }
        }
    }

    private <RespT extends MessageLite> RespT handleExistingRecord(StringRedisTemplate redisTemplate,
                                                                   String redisKey,
                                                                   String requestHash,
                                                                   Parser<RespT> responseParser) {
        try {
            String raw = redisTemplate.opsForValue().get(redisKey);
            if (raw == null || raw.isBlank()) {
                throw Status.ABORTED
                        .withDescription("Requisição com esta x-idempotency-key já está em processamento. Tente novamente.")
                        .asRuntimeException();
            }
            GrpcIdempotencyRecord record = objectMapper.readValue(raw, GrpcIdempotencyRecord.class);
            if ("PROCESSING".equals(record.status())) {
                throw Status.ABORTED
                        .withDescription("Requisição com esta x-idempotency-key já está em processamento.")
                        .asRuntimeException();
            }
            if (!requestHash.equals(record.requestHash())) {
                throw Status.ALREADY_EXISTS
                        .withDescription("Metadata x-idempotency-key já utilizada com payload diferente.")
                        .asRuntimeException();
            }
            byte[] decoded = Base64.getDecoder().decode(record.responseBase64());
            return responseParser.parseFrom(decoded);
        } catch (io.grpc.StatusRuntimeException e) {
            throw e;
        } catch (InvalidProtocolBufferException e) {
            LOG.warn("Falha ao desserializar resposta Protobuf de idempotência: {}", e.getMessage());
            throw Status.ABORTED
                    .withDescription("Não foi possível recuperar a resposta idempotente.")
                    .asRuntimeException();
        } catch (Exception e) {
            LOG.warn("Falha ao ler registro de idempotência gRPC no Redis: {}", e.getMessage());
            throw Status.ABORTED
                    .withDescription("Não foi possível confirmar o status da x-idempotency-key. Tente novamente.")
                    .asRuntimeException();
        }
    }

    private String sha256Hex(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    public record GrpcIdempotencyRecord(
            String status,
            String requestHash,
            String responseBase64
    ) {
    }
}
