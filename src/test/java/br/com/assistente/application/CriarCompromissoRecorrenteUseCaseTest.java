package br.com.assistente.application;

import br.com.assistente.application.usecase.CriarCompromissoRecorrenteUseCaseImpl;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase.CriarCompromissoCommand;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CriarCompromissoRecorrenteUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    @Mock
    private CompromissoRepositoryPort compromissoRepository;

    @Mock
    private LancamentoRepositoryPort lancamentoRepository;

    @Mock
    private CachePort cachePort;

    private CriarCompromissoRecorrenteUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new CriarCompromissoRecorrenteUseCaseImpl(
                usuarioRepository, compromissoRepository, lancamentoRepository, cachePort
        );
    }

    @Test
    @DisplayName("Deve criar compromisso recorrente válido, salvar no repositório e invalidar cache")
    void deveCriarCompromissoComSucesso() {
        Long idTelegram = 123456L;
        LocalDate dataInicio = LocalDate.of(2026, 12, 18);
        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("1000.00"), dataInicio);

        when(usuarioRepository.findByIdTelegram(idTelegram)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.save(any(CompromissoRecorrente.class))).thenAnswer(i -> i.getArgument(0));

        CriarCompromissoCommand command = new CriarCompromissoCommand(
                idTelegram, "Geladeira 4x", new BigDecimal("450.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 25, dataInicio
        );

        CompromissoRecorrente criado = useCase.executar(command);

        assertThat(criado).isNotNull();
        assertThat(criado.getDescricao()).isEqualTo("Geladeira 4x");
        assertThat(criado.getValor()).isEqualByComparingTo(new BigDecimal("450.00"));
        assertThat(criado.getParcelasRestantes()).isEqualTo(4);
        assertThat(criado.isAtivo()).isTrue();

        verify(lancamentoRepository, never()).save(any());
        verify(cachePort).invalidar(idTelegram);
    }

    @Test
    @DisplayName("Se dia de vencimento for exatamente hoje no cadastro, deve liquidar imediatamente")
    void deveLiquidarImediatamenteQuandoVencimentoCaiNoDiaDoCadastro() {
        Long idTelegram = 123456L;
        LocalDate hoje = LocalDate.of(2026, 12, 10);
        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("2000.00"), hoje);

        when(usuarioRepository.findByIdTelegram(idTelegram)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.save(any(CompromissoRecorrente.class))).thenAnswer(i -> i.getArgument(0));

        CriarCompromissoCommand command = new CriarCompromissoCommand(
                idTelegram, "Geladeira 4x", new BigDecimal("400.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 10, hoje
        );

        CompromissoRecorrente criado = useCase.executar(command);

        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("1600.00");
        assertThat(criado.getParcelasRestantes()).isEqualTo(3);
        verify(lancamentoRepository).save(any(Lancamento.class));
        verify(usuarioRepository).save(usuario);
        verify(cachePort).invalidar(idTelegram);
    }

    @Test
    @DisplayName("Deve rejeitar compromisso parcelado sem informar parcelas totais válidas")
    void deveRejeitarParceladoSemParcelas() {
        CriarCompromissoCommand command = new CriarCompromissoCommand(
                123L, "Compra inválida", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, null, 10, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(command))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("parcelas");
    }

    @Test
    @DisplayName("Deve rejeitar compromisso INDEFINIDO quando parcelasTotais for informado")
    void deveRejeitarIndefinidoComParcelasTotais() {
        CriarCompromissoCommand command = new CriarCompromissoCommand(
                123L, "Aluguel inválido", new BigDecimal("1500.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, 5, 10, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(command))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("INDEFINIDO não deve informar parcelas");
    }

    @Test
    @DisplayName("Deve rejeitar compromisso com dia de vencimento inválido fora de 1..31")
    void deveRejeitarDiaVencimentoInvalido() {
        CriarCompromissoCommand commandDiaZero = new CriarCompromissoCommand(
                123L, "Compra", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, 0, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(commandDiaZero))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Dia de vencimento");

        CriarCompromissoCommand commandDia32 = new CriarCompromissoCommand(
                123L, "Compra", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, 32, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(commandDia32))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Dia de vencimento");
    }

    @Test
    @DisplayName("Deve rejeitar comando com descrição em branco ou nulo")
    void deveRejeitarDescricaoEmBrancoOuNulo() {
        assertThatThrownBy(() -> useCase.executar(null))
                .isInstanceOf(RegraNegocioException.class);

        CriarCompromissoCommand commandDescVazia = new CriarCompromissoCommand(
                123L, "   ", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, 10, LocalDate.now()
        );

        assertThatThrownBy(() -> useCase.executar(commandDescVazia))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Descrição");
    }
}
