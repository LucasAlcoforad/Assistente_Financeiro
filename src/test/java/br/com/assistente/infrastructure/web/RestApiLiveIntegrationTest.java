package br.com.assistente.infrastructure.web;

import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.vo.FusoHorario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RestApiLiveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CachePort cachePort;

    @Test
    void deveExecutarFluxoCompletoRestEndToEndComLiquidacaoNoDiaDeVencimento() throws Exception {
        when(cachePort.obterResumo(anyLong())).thenReturn(Optional.empty());
        String telegramId = "777001";
        LocalDate hoje = LocalDate.now(FusoHorario.BRASILIA);

        // 1. Registrar usuario
        mockMvc.perform(post("/api/v1/usuarios/registro")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Lucas E2E\",\"saldoTotal\":3000.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoTotal").value(3000.00));

        // 2. Cadastrar compromisso parcelado com vencimento dia 10
        mockMvc.perform(post("/api/v1/compromissos-recorrentes")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Notebook 4x\",\"valor\":500.00,\"tipoFluxo\":\"SAIDA\",\"tipoRecorrencia\":\"PARCELADO\",\"parcelasTotais\":4,\"diaVencimento\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true));

        // 3. Registrar gasto diario de 50
        mockMvc.perform(post("/api/v1/lancamentos")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":50.00,\"tipoFluxo\":\"SAIDA\",\"frequencia\":\"DIARIO\",\"descricao\":\"Almoço\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valor").value(50.00));

        // 4. Listar lancamentos de hoje e compromissos ativos
        mockMvc.perform(get("/api/v1/lancamentos/hoje")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Almoço"));

        // 5. Virar para dia 1 do proximo mes -> parcela do dia 10 fica provisionada (saldoTotal=2950, saldoLivre=2450)
        LocalDate dia1ProximoMes = hoje.plusMonths(1).withDayOfMonth(1);
        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .param("dataSimulada", dia1ProximoMes.toString())
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataReferencia").value(dia1ProximoMes.toString()))
                .andExpect(jsonPath("$.totalGastoHoje").value(0))
                .andExpect(jsonPath("$.saldoTotal").value(2950.00))
                .andExpect(jsonPath("$.saldoLivre").value(2450.00));

        // 6. Passar pelo dia 10 do proximo mes -> liquida 500 do saldoTotal (2950 -> 2450), sem desconto duplo no saldoLivre
        LocalDate dia10ProximoMes = dia1ProximoMes.withDayOfMonth(10);
        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .param("dataSimulada", dia10ProximoMes.toString())
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataReferencia").value(dia10ProximoMes.toString()))
                .andExpect(jsonPath("$.saldoTotal").value(2450.00))
                .andExpect(jsonPath("$.saldoLivre").value(2450.00));

        // 7. Parcelas restantes decrementou de 4 para 3 e o lancamento mensal aparece no extrato do dia 10
        mockMvc.perform(get("/api/v1/compromissos-recorrentes")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].parcelasRestantes").value(3));

        mockMvc.perform(get("/api/v1/lancamentos/hoje")
                        .param("dataSimulada", dia10ProximoMes.toString())
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", telegramId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Notebook 4x"))
                .andExpect(jsonPath("$[0].frequencia").value("MENSAL"))
                .andExpect(jsonPath("$[0].valor").value(500.00));
    }
}
