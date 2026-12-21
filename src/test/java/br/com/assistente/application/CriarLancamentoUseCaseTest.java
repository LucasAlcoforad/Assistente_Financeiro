package br.com.assistente.application;

import br.com.assistente.application.usecase.CriarLancamentoUseCaseImpl;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase.CriarLancamentoCommand;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CriarLancamentoUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    @Mock
    private LancamentoRepositoryPort lancamentoRepository;

    @Mock
    private CachePort cachePort;

    @Mock
    private ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;

    private CriarLancamentoUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new CriarLancamentoUseCaseImpl(usuarioRepository, lancamentoRepository, cachePort, processarLazyRolloverUseCase);
    }

    @Test
    @DisplayName("Deve criar lançamento diário de saída, atualizar usuário e invalidar cache")
    void deveCriarLancamentoDiarioComSucesso() {
        Long idTelegram = 123456L;
        LocalDate hoje = LocalDate.of(2026, 11, 14);
        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("1000.00"), hoje);

        when(processarLazyRolloverUseCase.executar(idTelegram, hoje)).thenReturn(usuario);
        when(lancamentoRepository.save(any(Lancamento.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CriarLancamentoCommand command = new CriarLancamentoCommand(
                idTelegram, new BigDecimal("35.50"), TipoFluxo.SAIDA, Frequencia.DIARIO,
                "Almoço executivo", null, hoje
        );

        Lancamento lancamentoCriado = useCase.executar(command);

        assertThat(lancamentoCriado).isNotNull();
        assertThat(lancamentoCriado.getValor()).isEqualByComparingTo(new BigDecimal("35.50"));
        assertThat(lancamentoCriado.getDescricao()).isEqualTo("Almoço executivo");

        // Verifica que o saldo do usuário foi debitado e o cache foi invalidado
        ArgumentCaptor<Usuario> userCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(userCaptor.capture());
        Usuario userSalvo = userCaptor.getValue();
        assertThat(userSalvo.getSaldoTotal()).isEqualByComparingTo(new BigDecimal("964.50"));
        assertThat(userSalvo.getTotalGastoHoje()).isEqualByComparingTo(new BigDecimal("35.50"));

        verify(cachePort).invalidar(idTelegram);
    }

    @Test
    @DisplayName("Deve rejeitar valor menor ou igual a zero")
    void deveRejeitarValorInvalido() {
        CriarLancamentoCommand command = new CriarLancamentoCommand(
                123L, BigDecimal.ZERO, TipoFluxo.SAIDA, Frequencia.DIARIO,
                "Teste", null, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(command))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("maior que zero");
    }

    @Test
    @DisplayName("Deve rejeitar lançamento com parâmetros obrigatórios nulos")
    void deveRejeitarParametrosObrigatoriosNulos() {
        assertThatThrownBy(() -> useCase.executar(null))
                .isInstanceOf(RegraNegocioException.class);

        assertThatThrownBy(() -> useCase.executar(new CriarLancamentoCommand(
                null, BigDecimal.TEN, TipoFluxo.SAIDA, Frequencia.DIARIO, "Desc", null, null
        ))).isInstanceOf(RegraNegocioException.class)
          .hasMessageContaining("ID do Telegram");

        assertThatThrownBy(() -> useCase.executar(new CriarLancamentoCommand(
                123L, BigDecimal.TEN, null, Frequencia.DIARIO, "Desc", null, null
        ))).isInstanceOf(RegraNegocioException.class)
          .hasMessageContaining("tipo de fluxo");

        assertThatThrownBy(() -> useCase.executar(new CriarLancamentoCommand(
                123L, BigDecimal.TEN, TipoFluxo.SAIDA, null, "Desc", null, null
        ))).isInstanceOf(RegraNegocioException.class)
          .hasMessageContaining("frequência");
    }

    @Test
    @DisplayName("Deve falhar se usuário não existir")
    void deveFalharSeUsuarioNaoExistir() {
        Long idTelegram = 999L;
        when(processarLazyRolloverUseCase.executar(eq(idTelegram), any()))
                .thenThrow(new UsuarioNaoEncontradoException(idTelegram));

        CriarLancamentoCommand command = new CriarLancamentoCommand(
                idTelegram, new BigDecimal("10.00"), TipoFluxo.SAIDA, Frequencia.DIARIO,
                "Lanche", null, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(command))
                .isInstanceOf(UsuarioNaoEncontradoException.class);
    }
}
