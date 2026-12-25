package br.com.assistente.infrastructure.grpc;

import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.infrastructure.adapters.in.grpc.GrpcSecurityInterceptor;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarCompromissoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarLancamentoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.FrequenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarCompromissosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarLancamentosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.RegistrarUsuarioRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ResumoDiarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoFluxoProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoRecorrenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "grpc.server.in-process-name=test-assistente")
@AutoConfigureMockMvc
class GrpcServicesIntegrationTest {

    private static ManagedChannel channel;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CachePort cachePort;

    @BeforeAll
    static void initChannel() {
        channel = InProcessChannelBuilder.forName("test-assistente").directExecutor().build();
    }

    @AfterAll
    static void closeChannel() throws InterruptedException {
        if (channel != null) {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private <T extends AbstractStub<T>> T withHeaders(T stub, String token, String telegramId) {
        Metadata headers = new Metadata();
        if (token != null) {
            headers.put(GrpcSecurityInterceptor.SERVICE_TOKEN_KEY, token);
        }
        if (telegramId != null) {
            headers.put(GrpcSecurityInterceptor.TELEGRAM_ID_KEY, telegramId);
        }
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers));
    }

    @Test
    void deveRejeitarChamadasSemTokenOuComTelegramIdInvalido() {
        UsuarioGrpcServiceGrpc.UsuarioGrpcServiceBlockingStub semToken =
                withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), null, "888001");

        assertThatThrownBy(() -> semToken.obterResumoDiario(VazioRequest.getDefaultInstance()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
                .isEqualTo(Status.Code.UNAUTHENTICATED);

        UsuarioGrpcServiceGrpc.UsuarioGrpcServiceBlockingStub tokenErrado =
                withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), "wrong-token", "888001");

        assertThatThrownBy(() -> tokenErrado.obterResumoDiario(VazioRequest.getDefaultInstance()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
                .isEqualTo(Status.Code.UNAUTHENTICATED);

        UsuarioGrpcServiceGrpc.UsuarioGrpcServiceBlockingStub idInvalido =
                withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", "-10");

        assertThatThrownBy(() -> idInvalido.obterResumoDiario(VazioRequest.getDefaultInstance()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
                .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void deveRetornarNotFoundParaUsuarioInexistenteEInvalidArgumentParaRegraViolada() {
        when(cachePort.obterResumo(anyLong())).thenReturn(Optional.empty());

        UsuarioGrpcServiceGrpc.UsuarioGrpcServiceBlockingStub usuarioStub =
                withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", "999888777");

        assertThatThrownBy(() -> usuarioStub.obterResumoDiario(VazioRequest.getDefaultInstance()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
                .isEqualTo(Status.Code.NOT_FOUND);

        LancamentoGrpcServiceGrpc.LancamentoGrpcServiceBlockingStub lancStub =
                withHeaders(LancamentoGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", "999888777");

        assertThatThrownBy(() -> lancStub.criarLancamento(CriarLancamentoRequest.newBuilder()
                .setValorCentavos(1000L)
                .setTipoFluxo(TipoFluxoProto.TIPO_FLUXO_UNSPECIFIED)
                .setFrequencia(FrequenciaProto.DIARIO)
                .build()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
                .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void deveExecutarFluxoCompletoViaGrpcEInteroperarComRest() throws Exception {
        when(cachePort.obterResumo(anyLong())).thenReturn(Optional.empty());
        String telegramId = "888123";

        UsuarioGrpcServiceGrpc.UsuarioGrpcServiceBlockingStub usuarioStub =
                withHeaders(UsuarioGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", telegramId);
        LancamentoGrpcServiceGrpc.LancamentoGrpcServiceBlockingStub lancamentoStub =
                withHeaders(LancamentoGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", telegramId);
        CompromissoGrpcServiceGrpc.CompromissoGrpcServiceBlockingStub compromissoStub =
                withHeaders(CompromissoGrpcServiceGrpc.newBlockingStub(channel), "secret-bot-token", telegramId);

        // 1. Registrar usuario via gRPC com R$ 3.000,00 (300000 centavos)
        UsuarioResponse usuario = usuarioStub.registrarUsuario(RegistrarUsuarioRequest.newBuilder()
                .setNome("Lucas gRPC")
                .setSaldoTotalCentavos(300000L)
                .build());
        assertThat(usuario.getId()).isPositive();
        assertThat(usuario.getSaldoTotalCentavos()).isEqualTo(300000L);
        assertThat(usuario.getDataReferencia()).matches("\\d{4}-\\d{2}-\\d{2}");

        // 2. Cadastrar compromisso parcelado via gRPC (R$ 450,00 em 4x, vence dia 31 — pendente no mes atual)
        CompromissoResponse compromisso = compromissoStub.criarCompromisso(CriarCompromissoRequest.newBuilder()
                .setDescricao("Geladeira 4x")
                .setCategoria("Casa")
                .setValorCentavos(45000L)
                .setTipoFluxo(TipoFluxoProto.SAIDA)
                .setTipoRecorrencia(TipoRecorrenciaProto.PARCELADO)
                .setParcelasTotais(4)
                .setDiaVencimento(31)
                .build());
        assertThat(compromisso.getParcelasRestantes()).isEqualTo(4);
        assertThat(compromisso.getValorCentavos()).isEqualTo(45000L);
        assertThat(compromisso.getCategoria()).isEqualTo("Casa");

        // 3. Criar lancamento diario via gRPC (R$ 35,50) com categoria
        LancamentoResponse lancamento = lancamentoStub.criarLancamento(CriarLancamentoRequest.newBuilder()
                .setValorCentavos(3550L)
                .setTipoFluxo(TipoFluxoProto.SAIDA)
                .setFrequencia(FrequenciaProto.DIARIO)
                .setDescricao("Almoço gRPC")
                .setCategoria("Alimentação")
                .build());
        assertThat(lancamento.getValorCentavos()).isEqualTo(3550L);
        assertThat(lancamento.getDescricao()).isEqualTo("Almoço gRPC");
        assertThat(lancamento.getCategoria()).isEqualTo("Alimentação");

        // 4. Obter resumo via gRPC: saldoTotal = 2964.50 (296450), saldoLivre = 2514.50 (251450)
        ResumoDiarioResponse resumo = usuarioStub.obterResumoDiario(VazioRequest.getDefaultInstance());
        assertThat(resumo.getSaldoTotalCentavos()).isEqualTo(296450L);
        assertThat(resumo.getSaldoLivreCentavos()).isEqualTo(251450L);
        assertThat(resumo.getTotalGastoHojeCentavos()).isEqualTo(3550L);
        assertThat(resumo.getDiasRestantesMes()).isPositive();

        // 5. Listar lancamentos hoje e compromissos ativos via gRPC
        ListarLancamentosResponse lancamentosHoje = lancamentoStub.listarLancamentosHoje(VazioRequest.getDefaultInstance());
        assertThat(lancamentosHoje.getLancamentosList()).hasSize(1);
        assertThat(lancamentosHoje.getLancamentos(0).getDescricao()).isEqualTo("Almoço gRPC");

        ListarCompromissosResponse compromissosAtivos = compromissoStub.listarCompromissosAtivos(VazioRequest.getDefaultInstance());
        assertThat(compromissosAtivos.getCompromissosList()).hasSize(1);
        assertThat(compromissosAtivos.getCompromissos(0).getDescricao()).isEqualTo("Geladeira 4x");

        // 6. Interoperabilidade REST: consultar mesmo usuario via HTTP GET /api/v1/usuarios/me/resumo
        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoTotal").value(2964.50))
                .andExpect(jsonPath("$.saldoLivre").value(2514.50))
                .andExpect(jsonPath("$.totalGastoHoje").value(35.50));

        // 7. Fase 2 Analytics via RelatorioGrpcService
        var relatorioStub = withHeaders(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.RelatorioGrpcServiceGrpc.newBlockingStub(channel),
                "secret-bot-token", telegramId
        );
        var analise = relatorioStub.obterAnalisePeriodo(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.AnalisePeriodoRequest.getDefaultInstance()
        );
        assertThat(analise.getTotalSaidasCentavos()).isEqualTo(3550L);
        assertThat(analise.getFontesSaidaList()).hasSize(1);
        assertThat(analise.getFontesSaida(0).getCategoria()).isEqualTo("Alimentação");
        assertThat(analise.getDiasList()).isNotEmpty();

        // 8. Fase 2 CRUD via gRPC: atualizar e excluir lancamento + desativar compromisso
        var atualizado = lancamentoStub.atualizarLancamento(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.AtualizarLancamentoRequest.newBuilder()
                        .setId(lancamento.getId())
                        .setValorCentavos(5000L)
                        .setTipoFluxo(TipoFluxoProto.SAIDA)
                        .setFrequencia(FrequenciaProto.DIARIO)
                        .setDescricao("Almoço Atualizado")
                        .setCategoria("Alimentação")
                        .build()
        );
        assertThat(atualizado.getValorCentavos()).isEqualTo(5000L);

        var filtrado = lancamentoStub.listarLancamentosPorPeriodo(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarLancamentosPorPeriodoRequest.newBuilder()
                        .setCategoria("Alimentação")
                        .build()
        );
        assertThat(filtrado.getLancamentosList()).hasSize(1);

        lancamentoStub.excluirLancamento(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.IdRequest.newBuilder().setId(lancamento.getId()).build()
        );
        compromissoStub.desativarCompromisso(
                br.com.assistente.infrastructure.adapters.in.grpc.proto.IdRequest.newBuilder().setId(compromisso.getId()).build()
        );

        ResumoDiarioResponse aposExclusoes = usuarioStub.obterResumoDiario(VazioRequest.getDefaultInstance());
        assertThat(aposExclusoes.getSaldoTotalCentavos()).isEqualTo(300000L);
        assertThat(aposExclusoes.getSaldoLivreCentavos()).isEqualTo(300000L);
        assertThat(aposExclusoes.getTotalGastoHojeCentavos()).isEqualTo(0L);
    }
}
