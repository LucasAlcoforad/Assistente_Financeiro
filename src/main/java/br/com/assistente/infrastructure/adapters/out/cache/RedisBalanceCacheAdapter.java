package br.com.assistente.infrastructure.adapters.out.cache;

import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.vo.ResumoDiario;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
public class RedisBalanceCacheAdapter implements CachePort {

    private static final Logger LOG = LoggerFactory.getLogger(RedisBalanceCacheAdapter.class);
    private static final String KEY_PREFIX = "user:balance:";
    private static final Duration TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisBalanceCacheAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<ResumoDiario> obterResumo(Long idTelegram) {
        if (idTelegram == null) {
            return Optional.empty();
        }
        try {
            String json = redisTemplate.opsForValue().get(buildKey(idTelegram));
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, ResumoDiario.class));
        } catch (Exception e) {
            LOG.warn("Falha ao obter resumo do Redis para idTelegram {}: {}", idTelegram, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void salvarResumo(Long idTelegram, ResumoDiario resumo) {
        if (idTelegram == null || resumo == null) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(resumo);
            redisTemplate.opsForValue().set(buildKey(idTelegram), json, TTL);
        } catch (Exception e) {
            LOG.warn("Falha ao salvar resumo no Redis para idTelegram {}: {}", idTelegram, e.getMessage());
        }
    }

    @Override
    public void invalidar(Long idTelegram) {
        if (idTelegram == null) {
            return;
        }
        try {
            redisTemplate.delete(buildKey(idTelegram));
        } catch (Exception e) {
            LOG.warn("Falha ao invalidar cache no Redis para idTelegram {}: {}", idTelegram, e.getMessage());
        }
    }

    private String buildKey(Long idTelegram) {
        return KEY_PREFIX + idTelegram;
    }
}
