package br.com.assistente.application;

import br.com.assistente.application.usecase.AtualizarLancamentoUseCaseImpl;
import br.com.assistente.application.usecase.ExcluirLancamentoUseCaseImpl;
import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarLancamentoUseCase.AtualizarLancamentoCommand;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GerenciarLancamentoUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private LancamentoRepositoryPort lancamentoRepository;
    @Mock
    private CachePort cachePort;

    private AtualizarLancamentoUseCaseImpl atualizarUseCase;
    private ExcluirLancamentoUseCaseImpl excluirUseCase;

    @BeforeEach
    void setUp() {
        atualizarUseCase = new AtualizarLancamentoUseCaseImpl(usuarioRepository, lancamentoRepository, cachePort);
        excluirUseCase = new ExcluirLancamentoUseCaseImpl(usuarioRepository, lancamentoRepository, cachePort);
    }

    @Test
    void deveAtualizarLancamentoDeHojeRecalculandoSaldoETotalGastoHoje() {
        LocalDate hoje = LocalDate.of(2026, 12, 25);
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("950.00"), hoje,
                new BigDecimal("50.00"), BigDecimal.ZERO);
        Lancamento antigo = new Lancamento(10L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("50.00"), "Almoço", "Alimentação", hoje.atTime(12, 0), null);

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(lancamentoRepository.findById(10L)).thenReturn(Optional.of(antigo));
        when(lancamentoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Lancamento atualizado = atualizarUseCase.executar(new AtualizarLancamentoCommand(
                123L, 10L, new BigDecimal("80.00"), TipoFluxo.SAIDA, Frequencia.DIARIO, "Almoço Executivo", "Alimentação"
        ));

        assertThat(atualizado.getValor()).isEqualByComparingTo("80.00");
        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("920.00");
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo("80.00");
        verify(usuarioRepository).save(usuario);
        verify(cachePort).invalidar(123L);
    }

    @Test
    void deveExcluirLancamentoDeHojeReverendoSaldoEInvalidandoCache() {
        LocalDate hoje = LocalDate.of(2026, 12, 25);
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("950.00"), hoje,
                new BigDecimal("50.00"), BigDecimal.ZERO);
        Lancamento existente = new Lancamento(10L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("50.00"), "Almoço", "Alimentação", hoje.atTime(12, 0), null);

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(lancamentoRepository.findById(10L)).thenReturn(Optional.of(existente));

        excluirUseCase.executar(123L, 10L);

        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("1000.00");
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo("0.00");
        verify(lancamentoRepository).deleteById(10L);
        verify(usuarioRepository).save(usuario);
        verify(cachePort).invalidar(123L);
    }

    @Test
    void deveRejeitarExclusaoDeLancamentoDeOutroUsuario() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("1000.00"), LocalDate.of(2026, 12, 25));
        Lancamento deOutro = new Lancamento(77L, 2L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("20.00"), "Café", null, LocalDateTime.now(), null);

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(lancamentoRepository.findById(77L)).thenReturn(Optional.of(deOutro));

        assertThatThrownBy(() -> excluirUseCase.executar(123L, 77L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
