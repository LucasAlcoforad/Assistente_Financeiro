package br.com.assistente.application;

import br.com.assistente.application.usecase.ProcessarLazyRolloverUseCaseImpl;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.HistoricoDiario;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.HistoricoDiarioRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcessarLazyRolloverUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    @Mock
    private CompromissoRepositoryPort compromissoRepository;

    @Mock
    private LancamentoRepositoryPort lancamentoRepository;

    @Mock
    private HistoricoDiarioRepositoryPort historicoDiarioRepository;

    @Mock
    private CachePort cachePort;

    private final CalculadoraFinanceira calculadora = new CalculadoraFinanceira();
    private ProcessarLazyRolloverUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new ProcessarLazyRolloverUseCaseImpl(
                usuarioRepository, compromissoRepository, lancamentoRepository,
                historicoDiarioRepository, cachePort, calculadora
        );
    }

    @Test
    @DisplayName("Quando data atual for posterior à dataReferencia, processa rollover, salva entidades e limpa cache")
    void deveProcessarRolloverSeNecessario() {
        Long idTelegram = 123456L;
        LocalDate ontem = LocalDate.of(2026, 11, 13);
        LocalDate hoje = LocalDate.of(2026, 11, 14);

        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("1000.00"), ontem,
                new BigDecimal("50.00"), BigDecimal.ZERO);

        when(usuarioRepository.findByIdTelegram(idTelegram)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario usuarioAtualizado = useCase.executar(idTelegram, hoje);

        assertThat(usuarioAtualizado.getDataReferencia()).isEqualTo(hoje);
        assertThat(usuarioAtualizado.getTotalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);

        verify(historicoDiarioRepository).save(any(HistoricoDiario.class));
        verify(usuarioRepository).save(usuario);
        verify(cachePort).invalidar(idTelegram);
    }

    @Test
    @DisplayName("Quando data atual for igual à dataReferencia, não faz alterações desnecessárias")
    void naoDeveProcessarSeJaEstiverAtualizado() {
        Long idTelegram = 123456L;
        LocalDate hoje = LocalDate.of(2026, 11, 14);

        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("1000.00"), hoje,
                new BigDecimal("50.00"), BigDecimal.ZERO);

        when(usuarioRepository.findByIdTelegram(idTelegram)).thenReturn(Optional.of(usuario));

        Usuario resultado = useCase.executar(idTelegram, hoje);

        assertThat(resultado.getDataReferencia()).isEqualTo(hoje);
        verify(usuarioRepository, never()).save(any());
        verify(cachePort, never()).invalidar(anyLong());
    }

    @Test
    @DisplayName("Lança UsuarioNaoEncontradoException se usuário inexistente")
    void deveLancarExcecaoSeUsuarioInexistente() {
        when(usuarioRepository.findByIdTelegram(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.executar(999L, LocalDate.now()))
                .isInstanceOf(UsuarioNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Ao passar pelo dia de vencimento, deve descontar saldo total, gerar lançamento mensal e persistir compromisso")
    void deveLiquidarEPersistirCompromissoAoPassarDoVencimento() {
        Long idTelegram = 123456L;
        LocalDate outubro = LocalDate.of(2026, 10, 31);
        LocalDate diaVencimento = LocalDate.of(2026, 11, 5);

        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("2000.00"), outubro);

        CompromissoRecorrente parcelado = new CompromissoRecorrente(
                10L, 1L, "Parcela 2x", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 2, 2, 5, true, outubro
        );

        when(usuarioRepository.findByIdTelegram(idTelegram)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of(parcelado));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario atualizado = useCase.executar(idTelegram, diaVencimento);

        assertThat(atualizado.getDataReferencia()).isEqualTo(diaVencimento);
        assertThat(atualizado.getSaldoTotal()).isEqualByComparingTo("1900.00");
        assertThat(parcelado.getParcelasRestantes()).isEqualTo(1);
        verify(lancamentoRepository).save(any(Lancamento.class));
        verify(compromissoRepository).save(parcelado);
        verify(historicoDiarioRepository).save(any(HistoricoDiario.class));
        verify(usuarioRepository).save(usuario);
        verify(cachePort).invalidar(idTelegram);
    }
}
