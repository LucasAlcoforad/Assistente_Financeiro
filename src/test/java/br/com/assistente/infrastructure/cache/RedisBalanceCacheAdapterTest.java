package br.com.assistente.infrastructure.cache;

import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.out.cache.RedisBalanceCacheAdapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisBalanceCacheAdapterTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private ObjectMapper objectMapper;
    private RedisBalanceCacheAdapter adapter;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
        adapter = new RedisBalanceCacheAdapter(redisTemplate, objectMapper);
    }

    @Test
    void deveSalvarERecuperarResumoComSerializacaoJsonReal() throws Exception {
        ResumoDiario resumo = new ResumoDiario(
                123L, new BigDecimal("2000.00"), new BigDecimal("1500.00"),
                new BigDecimal("100.00"), new BigDecimal("70.00"),
                new BigDecimal("30.00"), BigDecimal.ZERO, 15, LocalDate.of(2026, 11, 14)
        );

        adapter.salvarResumo(123L, resumo);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps).set(eq("user:balance:123"), jsonCaptor.capture(), eq(Duration.ofHours(24)));

        when(valueOps.get("user:balance:123")).thenReturn(jsonCaptor.getValue());

        Optional<ResumoDiario> recuperado = adapter.obterResumo(123L);
        assertThat(recuperado).isPresent();
        assertThat(recuperado.get().saldoTotal()).isEqualByComparingTo("2000.00");
        assertThat(recuperado.get().dataReferencia()).isEqualTo(LocalDate.of(2026, 11, 14));
    }

    @Test
    void deveRetornarVazioQuandoChaveNaoExisteOuRedisFalha() {
        when(valueOps.get("user:balance:999")).thenReturn(null);
        assertThat(adapter.obterResumo(999L)).isEmpty();

        when(valueOps.get("user:balance:123")).thenThrow(new RuntimeException("Redis timeout"));
        assertThat(adapter.obterResumo(123L)).isEmpty();
    }

    @Test
    void deveInvalidarChaveNoRedis() {
        adapter.invalidar(123L);
        verify(redisTemplate).delete("user:balance:123");
    }

    @Test
    void deveIgnorarChamadasComIdNulo() {
        assertThat(adapter.obterResumo(null)).isEmpty();
        adapter.salvarResumo(null, null);
        adapter.invalidar(null);
        verify(valueOps, never()).set(any(), any(), any(Duration.class));
        verify(redisTemplate, never()).delete(any(String.class));
    }
}
