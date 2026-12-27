package br.com.assistente.infrastructure.adapters.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(IdempotencyFilter.class);

    public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String HEADER_IDEMPOTENCY_REPLAYED = "Idempotency-Replayed";
    private static final String KEY_PREFIX = "idempotency:";
    private static final int MAX_KEY_LENGTH = 128;
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);
    private static final Duration RESPONSE_TTL = Duration.ofHours(24);
    private static final Set<String> IDEMPOTENT_POST_PATHS = Set.of(
            "/api/v1/lancamentos",
            "/api/v1/compromissos-recorrentes"
    );

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final ObjectMapper objectMapper;

    public IdempotencyFilter(ObjectProvider<StringRedisTemplate> redisTemplateProvider,
                             ObjectMapper objectMapper) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri == null || !IDEMPOTENT_POST_PATHS.contains(uri)) {
            return true;
        }
        String key = request.getHeader(HEADER_IDEMPOTENCY_KEY);
        return key == null || key.isBlank();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String idempotencyKey = request.getHeader(HEADER_IDEMPOTENCY_KEY).trim();
        if (idempotencyKey.length() > MAX_KEY_LENGTH) {
            writeError(response, HttpStatus.BAD_REQUEST,
                    "Header Idempotency-Key deve ter no máximo " + MAX_KEY_LENGTH + " caracteres.");
            return;
        }

        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String telegramId = resolveTelegramId(request);
        String redisKey = KEY_PREFIX + telegramId + ":" + request.getMethod() + ":" + request.getRequestURI() + ":" + idempotencyKey;

        CachedBodyHttpServletRequest cachedRequest = new CachedBodyHttpServletRequest(request);
        String requestHash = sha256Hex(cachedRequest.getCachedBody());

        Boolean acquired;
        try {
            String processingPayload = objectMapper.writeValueAsString(
                    new IdempotencyRecord("PROCESSING", requestHash, 0, null)
            );
            acquired = redisTemplate.opsForValue().setIfAbsent(redisKey, processingPayload, LOCK_TTL);
        } catch (Exception e) {
            LOG.warn("Falha ao consultar Redis para idempotência (seguindo sem lock): {}", e.getMessage());
            filterChain.doFilter(cachedRequest, response);
            return;
        }

        if (Boolean.FALSE.equals(acquired)) {
            handleExistingRecord(redisTemplate, redisKey, requestHash, response);
            return;
        }

        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        boolean completed = false;
        try {
            filterChain.doFilter(cachedRequest, wrappedResponse);
            int status = wrappedResponse.getStatus();
            if (status >= 200 && status < 300) {
                String responseBody = new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
                String completedPayload = objectMapper.writeValueAsString(
                        new IdempotencyRecord("COMPLETED", requestHash, status, responseBody)
                );
                try {
                    redisTemplate.opsForValue().set(redisKey, completedPayload, RESPONSE_TTL);
                    completed = true;
                } catch (Exception e) {
                    LOG.warn("Falha ao persistir resposta de idempotência no Redis: {}", e.getMessage());
                }
            }
            wrappedResponse.copyBodyToResponse();
        } finally {
            if (!completed) {
                try {
                    redisTemplate.delete(redisKey);
                } catch (Exception e) {
                    LOG.warn("Falha ao limpar lock de idempotência no Redis: {}", e.getMessage());
                }
            }
        }
    }

    private void handleExistingRecord(StringRedisTemplate redisTemplate,
                                      String redisKey,
                                      String requestHash,
                                      HttpServletResponse response) throws IOException {
        try {
            String raw = redisTemplate.opsForValue().get(redisKey);
            if (raw == null || raw.isBlank()) {
                writeError(response, HttpStatus.CONFLICT,
                        "Requisição com esta Idempotency-Key já está em processamento. Tente novamente.");
                return;
            }
            IdempotencyRecord record = objectMapper.readValue(raw, IdempotencyRecord.class);
            if ("PROCESSING".equals(record.status())) {
                writeError(response, HttpStatus.CONFLICT,
                        "Requisição com esta Idempotency-Key já está em processamento.");
                return;
            }
            if (!requestHash.equals(record.requestHash())) {
                writeError(response, HttpStatus.CONFLICT,
                        "Idempotency-Key já utilizada com payload diferente.");
                return;
            }
            response.setStatus(record.httpStatus());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.setHeader(HEADER_IDEMPOTENCY_REPLAYED, "true");
            if (record.responseBody() != null) {
                response.getWriter().write(record.responseBody());
            }
        } catch (Exception e) {
            LOG.warn("Falha ao ler registro de idempotência no Redis: {}", e.getMessage());
            writeError(response, HttpStatus.CONFLICT,
                    "Não foi possível confirmar o status da Idempotency-Key. Tente novamente.");
        }
    }

    private String resolveTelegramId(HttpServletRequest request) {
        Object attr = request.getAttribute(SecurityFilter.ATTRIBUTE_TELEGRAM_ID);
        if (attr != null) {
            return String.valueOf(attr);
        }
        String header = request.getHeader(SecurityFilter.HEADER_TELEGRAM_ID);
        return (header != null && !header.isBlank()) ? header.trim() : "unknown";
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of("erro", message));
    }

    private String sha256Hex(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    public record IdempotencyRecord(
            String status,
            String requestHash,
            int httpStatus,
            String responseBody
    ) {
    }

    private static class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {
        private final byte[] cachedBody;

        CachedBodyHttpServletRequest(HttpServletRequest request) throws IOException {
            super(request);
            this.cachedBody = request.getInputStream().readAllBytes();
        }

        byte[] getCachedBody() {
            return cachedBody;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream bais = new ByteArrayInputStream(cachedBody);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return bais.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }

                @Override
                public int read() {
                    return bais.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
