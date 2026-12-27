package br.com.assistente.infrastructure.web;

import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.web.GlobalExceptionHandler;
import br.com.assistente.infrastructure.adapters.in.web.SecurityFilter;
import br.com.assistente.infrastructure.adapters.in.web.UsuarioController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UsuarioController.class)
@Import({SecurityFilter.class, GlobalExceptionHandler.class})
class SecurityFilterTest {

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
    private UsuarioRepositoryPort usuarioRepository;

    @Test
    void deveRetornar401QuandoTokenAusenteOuInvalido() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro").exists());

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "token-errado")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornar400QuandoTelegramIdAusenteInvalidoZeroOuNegativo() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "abc"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "-50"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devePermitirPreflightOptionsSemAutenticacao() throws Exception {
        mockMvc.perform(options("/api/v1/usuarios/me/resumo"))
                .andExpect(status().isOk());
    }

    @Test
    void devePermitirAcessoQuandoHeadersValidos() throws Exception {
        when(obterResumoDiarioUseCase.executar(eq(123L), isNull())).thenReturn(new ResumoDiario(
                123L, new BigDecimal("1000.00"), new BigDecimal("1000.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, 10, LocalDate.of(2026, 11, 21)
        ));

        mockMvc.perform(get("/api/v1/usuarios/me/resumo")
                        .header("X-Service-Token", "secret-bot-token")
                        .header("X-Telegram-Id", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idTelegram").value(123));
    }
}
