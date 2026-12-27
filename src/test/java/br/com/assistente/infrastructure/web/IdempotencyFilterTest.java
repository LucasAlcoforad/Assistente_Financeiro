package br.com.assistente.infrastructure.adapters.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyFilterTest {

    @Mock
    private ObjectProvider<StringRedisTemplate> redisProvider;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private IdempotencyFilter filter;

    @BeforeEach
    void setUp() {
        filter = new IdempotencyFilter(redisProvider, objectMapper);
    }

    @Test
    @DisplayName("Sem header Idempotency-Key deve passar direto sem consultar Redis")
    void devePassarDiretoSemIdempotencyKey() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lancamentos");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicInteger calls = new AtomicInteger();

        FilterChain chain = (req, res) -> calls.incrementAndGet();
        filter.doFilter(request, response, chain);

        assertThat(calls.get()).isEqualTo(1);
        verifyNoInteractions(redisProvider, redisTemplate);
    }

    @Test
    @DisplayName("Primeira requisição com Idempotency-Key executa controller e salva resposta 201 no Redis")
    void deveExecutarESalvarRespostaNaPrimeiraChamada() throws Exception {
        when(redisProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lancamentos");
        request.addHeader(SecurityFilter.HEADER_TELEGRAM_ID, "990105");
        request.addHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, "tg-update-1001");
        request.setContent("{\"valor\":45.50}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            MockHttpServletResponse httpRes = (MockHttpServletResponse) ((jakarta.servlet.http.HttpServletResponseWrapper) res).getResponse();
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ((jakarta.servlet.http.HttpServletResponse) res).setStatus(201);
            res.getWriter().write("{\"id\":88,\"valor\":45.50}");
        };

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":88,\"valor\":45.50}");
        verify(valueOps).set(eq("idempotency:990105:POST:/api/v1/lancamentos:tg-update-1001"),
                contains("\"status\":\"COMPLETED\""), eq(Duration.ofHours(24)));
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("Retry com mesma Idempotency-Key e mesmo payload devolve resposta em cache sem reexecutar controller")
    void deveReproduzirRespostaEmRetryComMesmoPayload() throws Exception {
        String body = "{\"valor\":45.50}";
        when(redisProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        // Calcula o mesmo hash da requisição simulando registro COMPLETED salvo no Redis
        String hash = java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(body.getBytes(StandardCharsets.UTF_8))
        );
        String stored = objectMapper.writeValueAsString(
                new IdempotencyFilter.IdempotencyRecord("COMPLETED", hash, 201, "{\"id\":88,\"valor\":45.50}")
        );
        when(valueOps.get("idempotency:990105:POST:/api/v1/lancamentos:tg-update-1001")).thenReturn(stored);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lancamentos");
        request.addHeader(SecurityFilter.HEADER_TELEGRAM_ID, "990105");
        request.addHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, "tg-update-1001");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicInteger calls = new AtomicInteger();
        filter.doFilter(request, response, (req, res) -> calls.incrementAndGet());

        assertThat(calls.get()).isZero();
        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_REPLAYED)).isEqualTo("true");
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":88,\"valor\":45.50}");
    }

    @Test
    @DisplayName("Reutilizar mesma Idempotency-Key com payload diferente deve retornar 409 Conflict")
    void deveRetornar409QuandoPayloadForDiferente() throws Exception {
        when(redisProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        String stored = objectMapper.writeValueAsString(
                new IdempotencyFilter.IdempotencyRecord("COMPLETED", "hash-diferente", 201, "{\"id\":88}")
        );
        when(valueOps.get(anyString())).thenReturn(stored);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lancamentos");
        request.addHeader(SecurityFilter.HEADER_TELEGRAM_ID, "990105");
        request.addHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, "tg-update-1001");
        request.setContent("{\"valor\":99.90}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("payload diferente");
    }

    @Test
    @DisplayName("Requisição concorrente enquanto chave está PROCESSING deve retornar 409 Conflict")
    void deveRetornar409QuandoRequisicaoAindaEstiverEmProcessamento() throws Exception {
        when(redisProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        String stored = objectMapper.writeValueAsString(
                new IdempotencyFilter.IdempotencyRecord("PROCESSING", "qualquer", 0, null)
        );
        when(valueOps.get(anyString())).thenReturn(stored);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/compromissos-recorrentes");
        request.addHeader(SecurityFilter.HEADER_TELEGRAM_ID, "990105");
        request.addHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, "tg-btn-42");
        request.setContent("{\"valor\":300.00}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("já está em processamento");
    }

    @Test
    @DisplayName("Se o controller retornar 400, deve liberar lock no Redis para permitir nova tentativa")
    void deveLiberarLockQuandoControllerRetornarErro4xx() throws Exception {
        when(redisProvider.getIfAvailable()).thenReturn(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lancamentos");
        request.addHeader(SecurityFilter.HEADER_TELEGRAM_ID, "990105");
        request.addHeader(IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, "tg-update-err");
        request.setContent("{\"valor\":-5}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            ((jakarta.servlet.http.HttpServletResponse) res).setStatus(400);
            res.getWriter().write("{\"erro\":\"Valor inválido\"}");
        });

        assertThat(response.getStatus()).isEqualTo(400);
        verify(redisTemplate).delete("idempotency:990105:POST:/api/v1/lancamentos:tg-update-err");
    }
}
