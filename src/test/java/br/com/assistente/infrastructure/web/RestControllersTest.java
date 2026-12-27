package br.com.assistente.infrastructure.web;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase;
import br.com.assistente.domain.ports.in.AtualizarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.AtualizarLancamentoUseCase;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase;
import br.com.assistente.domain.ports.in.DesativarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.ExcluirLancamentoUseCase;
import br.com.assistente.domain.ports.in.ListarLancamentosPorPeriodoUseCase;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import br.com.assistente.infrastructure.adapters.in.web.CompromissoRecorrenteController;
import br.com.assistente.infrastructure.adapters.in.web.GlobalExceptionHandler;
import br.com.assistente.infrastructure.adapters.in.web.LancamentoController;
import br.com.assistente.infrastructure.adapters.in.web.SecurityFilter;
import br.com.assistente.infrastructure.adapters.in.web.UsuarioController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {UsuarioController.class, LancamentoController.class, CompromissoRecorrenteController.class})
@Import({SecurityFilter.class, GlobalExceptionHandler.class})
class RestControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ObterResumoDiarioUseCase obterResumoDiarioUseCase;
    @MockitoBean
    private RegistrarUsuarioUseCase registrarUsuarioUseCase;
    @MockitoBean
    private AtualizarPerfilUsuarioUseCase atualizarPerfilUsuarioUseCase;
    @MockitoBean
    private AjustarSaldoUsuarioUseCase ajustarSaldoUsuarioUseCase;
    @MockitoBean
    private CriarLancamentoUseCase criarLancamentoUseCase;
    @MockitoBean
    private AtualizarLancamentoUseCase atualizarLancamentoUseCase;
    @MockitoBean
    private ExcluirLancamentoUseCase excluirLancamentoUseCase;
    @MockitoBean
    private ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase;
    @MockitoBean
    private CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase;
    @MockitoBean
    private AtualizarCompromissoRecorrenteUseCase atualizarCompromissoRecorrenteUseCase;
    @MockitoBean
    private DesativarCompromissoRecorrenteUseCase desativarCompromissoRecorrenteUseCase;
    @MockitoBean
    private LancamentoRepositoryPort lancamentoRepository;
    @MockitoBean
    private CompromissoRepositoryPort compromissoRepository;
    @MockitoBean
    private UsuarioRepositoryPort usuarioRepository;

    @Test
    void deveRegistrarUsuarioCom201() throws Exception {
        when(registrarUsuarioUseCase.executar(any())).thenReturn(
                new Usuario(1L, 123L, "Lucas", new BigDecimal("2500.00"), LocalDate.of(2026, 11, 14))
        );

        mockMvc.perform(post("/api/v1/usuarios/registro")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Lucas\",\"saldoTotal\":2500.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idTelegram").value(123))
                .andExpect(jsonPath("$.saldoTotal").value(2500.00));
    }

    @Test
    void deveRetornar404QuandoUsuarioNaoEncontradoNoResumo() throws Exception {
        when(obterResumoDiarioUseCase.executar(eq(999L), isNull()))
                .thenThrow(new UsuarioNaoEncontradoException(999L));

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void deveCriarLancamentoCom201ERejeitarPayloadInvalidoCom400() throws Exception {
        when(criarLancamentoUseCase.executar(any())).thenReturn(new Lancamento(
                10L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("35.50"), "Almoço", LocalDateTime.of(2026, 11, 14, 12, 0), null
        ));

        mockMvc.perform(post("/api/v1/lancamentos")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":35.50,\"tipoFluxo\":\"SAIDA\",\"frequencia\":\"DIARIO\",\"descricao\":\"Almoço\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.valor").value(35.50));

        mockMvc.perform(post("/api/v1/lancamentos")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":0,\"tipoFluxo\":\"SAIDA\",\"frequencia\":\"DIARIO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void deveCriarCompromissoCom201() throws Exception {
        when(criarCompromissoRecorrenteUseCase.executar(any())).thenReturn(new CompromissoRecorrente(
                3L, 1L, "Monitor 4x", new BigDecimal("250.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 4, 10, true, LocalDate.of(2026, 11, 14)
        ));

        mockMvc.perform(post("/api/v1/compromissos-recorrentes")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Monitor 4x\",\"valor\":250.00,\"tipoFluxo\":\"SAIDA\",\"tipoRecorrencia\":\"PARCELADO\",\"parcelasTotais\":4,\"diaVencimento\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parcelasRestantes").value(4))
                .andExpect(jsonPath("$.valorTotalRestante").value(1000.00))
                .andExpect(jsonPath("$.parcelaAtual").value(1));
    }

    @Test
    void deveRetornarErroEstruturadoComCodeEFieldErrorsParaParametroInvalidoEValidacao() throws Exception {
        mockMvc.perform(get("/api/v1/lancamentos")
                        .param("tipoFluxo", "INVALIDO")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAMETRO_INVALIDO"))
                .andExpect(jsonPath("$.erro").exists())
                .andExpect(jsonPath("$.fieldErrors[0].campo").value("tipoFluxo"));

        mockMvc.perform(post("/api/v1/lancamentos")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDACAO_INVALIDA"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
    }

    @Test
    void devePaginarEFiltrarPorBuscaESemCategoriaNoExtrato() throws Exception {
        Lancamento l1 = new Lancamento(1L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("50.00"), "Café com cliente", "Alimentação", LocalDateTime.of(2026, 12, 27, 10, 0), null);
        Lancamento l2 = new Lancamento(2L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("30.00"), "Uber aeroporto", null, LocalDateTime.of(2026, 12, 27, 11, 0), null);
        when(listarLancamentosPorPeriodoUseCase.executar(any())).thenReturn(java.util.List.of(l1, l2));

        mockMvc.perform(get("/api/v1/lancamentos")
                        .param("busca", "cafe")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].dataLancamento").value("2026-12-27T10:00:00-03:00"));

        mockMvc.perform(get("/api/v1/lancamentos")
                        .param("semCategoria", "true")
                        .param("page", "0")
                        .param("size", "1")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2));
    }
}
