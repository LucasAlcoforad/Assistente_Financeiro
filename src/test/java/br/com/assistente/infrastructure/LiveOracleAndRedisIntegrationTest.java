package br.com.assistente.infrastructure;

import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.grpc.GrpcSecurityInterceptor;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarCompromissoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarLancamentoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.FrequenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.RegistrarUsuarioRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ResumoDiarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoFluxoProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoRecorrenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import br.com.assistente.infrastructure.adapters.out.persistence.repository.SpringUsuarioJpaRepository;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "RUN_LIVE_INFRA_TESTS", matches = "true")
@SpringBootTest(properties = {
        "spring.config.import=optional:file:.env[.properties],optional:file:../.env[.properties]",
        "spring.datasource.url=jdbc:oracle:thin:@localhost:1521/FREEPDB1",
        "spring.datasource.username=${ORACLE_USER}",
        "spring.datasource.password=${ORACLE_PASSWORD}",
        "spring.datasource.driver-class-name=oracle.jdbc.OracleDriver",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379",
        "spring.data.redis.password=${REDIS_PASSWORD:}",
        "grpc.server.in-process-name=live-infra-assistente",
        "grpc.server.port=-1"
})
@AutoConfigureMockMvc
class LiveOracleAndRedisIntegrationTest {

    private static ManagedChannel channel;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CachePort cachePort;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private SpringUsuarioJpaRepository usuarioJpaRepository;

    @BeforeAll
    static void initChannel() {
        channel = InProcessChannelBuilder.forName("live-infra-assistente").directExecutor().build();
    }

    @AfterAll
    static void closeChannel() throws InterruptedException {
        if (channel != null) {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private <T extends AbstractStub<T>> T withHeaders(T stub, long telegramId) {
        Metadata headers = new Metadata();
        headers.put(GrpcSecurityInterceptor.SERVICE_TOKEN_KEY, "secret-bot-token");
        headers.put(GrpcSecurityInterceptor.TELEGRAM_ID_KEY, String.valueOf(telegramId));
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers));
    }

    @Test
    void deveSalvarLerEInvalidarNoRedisReal() {
        long idTelegram = 990001L;
        String redisKey = "user:balance:" + idTelegram;
        try {
            ResumoDiario resumo = new ResumoDiario(
                    idTelegram, new BigDecimal("2500.00"), new BigDecimal("2000.00"),
                    new BigDecimal("100.00"), new BigDecimal("64.50"),
                    new BigDecimal("35.50"), BigDecimal.ZERO, 20, LocalDate.of(2026, 12, 18)
            );

            cachePort.salvarResumo(idTelegram, resumo);

            assertThat(redisTemplate.hasKey(redisKey)).isTrue();
            assertThat(redisTemplate.getExpire(redisKey)).isPositive();

            Optional<ResumoDiario> lido = cachePort.obterResumo(idTelegram);
            assertThat(lido).isPresent();
            assertThat(lido.get().saldoTotal()).isEqualByComparingTo("2500.00");
            assertThat(lido.get().saldoDiarioRestanteHoje()).isEqualByComparingTo("64.50");

            cachePort.invalidar(idTelegram);
            assertThat(redisTemplate.hasKey(redisKey)).isFalse();
        } finally {
            redisTemplate.delete(redisKey);
        }
    }

    @Test
    void deveExecutarFluxoRealContraOracleERedisComGrpcERest() throws Exception {
        long idTelegram = 990002L;
        String redisKey = "user:balance:" + idTelegram;

        try {
            redisTemplate.delete(redisKey);

            var usuarioStub = withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), idTelegram);
            var lancamentoStub = withHeaders(LancamentoGrpcServiceGrpc.newBlockingStub(channel), idTelegram);
            var compromissoStub = withHeaders(CompromissoGrpcServiceGrpc.newBlockingStub(channel), idTelegram);

            // 1. Registrar usuario via gRPC (salva no Oracle real)
            usuarioStub.registrarUsuario(RegistrarUsuarioRequest.newBuilder()
                    .setNome("Lucas Live Oracle+Redis")
                    .setSaldoTotalCentavos(400000L)
                    .build());

            // 2. Criar compromisso fixo via gRPC (R$ 1.000,00, vence dia 31 — pendente no mes atual)
            compromissoStub.criarCompromisso(CriarCompromissoRequest.newBuilder()
                    .setDescricao("Aluguel Live")
                    .setValorCentavos(100000L)
                    .setTipoFluxo(TipoFluxoProto.SAIDA)
                    .setTipoRecorrencia(TipoRecorrenciaProto.INDEFINIDO)
                    .setDiaVencimento(31)
                    .build());

            // 3. Criar gasto diario via gRPC (R$ 45,50)
            lancamentoStub.criarLancamento(CriarLancamentoRequest.newBuilder()
                    .setValorCentavos(4550L)
                    .setTipoFluxo(TipoFluxoProto.SAIDA)
                    .setFrequencia(FrequenciaProto.DIARIO)
                    .setDescricao("Almoço Live")
                    .build());

            // 4. Obter resumo via gRPC -> popula Redis real
            assertThat(redisTemplate.hasKey(redisKey)).isFalse();
            ResumoDiarioResponse resumoGrpc = usuarioStub.obterResumoDiario(VazioRequest.getDefaultInstance());
            assertThat(resumoGrpc.getSaldoTotalCentavos()).isEqualTo(395450L);
            assertThat(resumoGrpc.getSaldoLivreCentavos()).isEqualTo(295450L);
            assertThat(resumoGrpc.getTotalGastoHojeCentavos()).isEqualTo(4550L);
            assertThat(redisTemplate.hasKey(redisKey)).isTrue();

            // 5. Consultar via REST -> acerta cache Redis populado pelo gRPC
            mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                            .header("X-Service-Token", "secret-bot-token")
                            .header("X-Telegram-Id", String.valueOf(idTelegram)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.saldoTotal").value(3954.50))
                    .andExpect(jsonPath("$.saldoLivre").value(2954.50))
                    .andExpect(jsonPath("$.totalGastoHoje").value(45.50));

            // 6. Criar novo lancamento via REST (R$ 14,50) -> invalida Redis real
            mockMvc.perform(post("/api/v1/lancamentos")
                            .header("X-Service-Token", "secret-bot-token")
                            .header("X-Telegram-Id", String.valueOf(idTelegram))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"valor\":14.50,\"tipoFluxo\":\"SAIDA\",\"frequencia\":\"DIARIO\",\"descricao\":\"Café Live\"}"))
                    .andExpect(status().isCreated());

            assertThat(redisTemplate.hasKey(redisKey)).isFalse();

            // 7. Novo resumo via gRPC -> recalcula do Oracle (3940.00 / 2940.00 / gasto 60.00) e repopula Redis
            ResumoDiarioResponse resumoAtualizado = usuarioStub.obterResumoDiario(VazioRequest.getDefaultInstance());
            assertThat(resumoAtualizado.getSaldoTotalCentavos()).isEqualTo(394000L);
            assertThat(resumoAtualizado.getSaldoLivreCentavos()).isEqualTo(294000L);
            assertThat(resumoAtualizado.getTotalGastoHojeCentavos()).isEqualTo(6000L);
            assertThat(redisTemplate.hasKey(redisKey)).isTrue();
        } finally {
            redisTemplate.delete(redisKey);
            usuarioJpaRepository.findByIdTelegram(idTelegram).ifPresent(usuarioJpaRepository::delete);
        }
    }
}
