package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.CompromissoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarCompromissoRecorrenteUseCase.AtualizarCompromissoCommand;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GerenciarCompromissoUseCaseTest {

    private static final Long TELEGRAM_ID = 123456L;
    private static final Long USER_ID = 1L;

    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private CompromissoRepositoryPort compromissoRepository;
    @Mock
    private CachePort cachePort;

    private AtualizarCompromissoRecorrenteUseCaseImpl atualizarUseCase;
    private DesativarCompromissoRecorrenteUseCaseImpl desativarUseCase;

    @BeforeEach
    void setUp() {
        atualizarUseCase = new AtualizarCompromissoRecorrenteUseCaseImpl(usuarioRepository, compromissoRepository, cachePort);
        desativarUseCase = new DesativarCompromissoRecorrenteUseCaseImpl(usuarioRepository, compromissoRepository, cachePort);
    }

    private Usuario usuario() {
        return new Usuario(USER_ID, TELEGRAM_ID, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 21),
                BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Test
    void desativaCompromissoAtivoEInvalidaCache() {
        CompromissoRecorrente fixo = new CompromissoRecorrente(10L, USER_ID, "Spotify", new BigDecimal("21.90"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 15, true, LocalDate.of(2026, 1, 1));

        when(usuarioRepository.findByIdTelegram(TELEGRAM_ID)).thenReturn(Optional.of(usuario()));
        when(compromissoRepository.findByIdAndUsuarioId(10L, USER_ID)).thenReturn(Optional.of(fixo));
        when(compromissoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CompromissoRecorrente result = desativarUseCase.executar(TELEGRAM_ID, 10L);

        assertFalse(result.isAtivo());
        verify(cachePort).invalidar(TELEGRAM_ID);
    }

    @Test
    void rejeitaDesativacaoQuandoNaoEncontradoOuJaInativo() {
        when(usuarioRepository.findByIdTelegram(TELEGRAM_ID)).thenReturn(Optional.of(usuario()));
        when(compromissoRepository.findByIdAndUsuarioId(99L, USER_ID)).thenReturn(Optional.empty());
        assertThrows(CompromissoNaoEncontradoException.class, () -> desativarUseCase.executar(TELEGRAM_ID, 99L));

        CompromissoRecorrente inativo = new CompromissoRecorrente(11L, USER_ID, "Netflix", new BigDecimal("44.90"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 10, false, LocalDate.of(2026, 1, 1));
        when(compromissoRepository.findByIdAndUsuarioId(11L, USER_ID)).thenReturn(Optional.of(inativo));
        assertThrows(RegraNegocioException.class, () -> desativarUseCase.executar(TELEGRAM_ID, 11L));
    }

    @Test
    void atualizaCamposDoCompromissoParceladoEInvalidaCache() {
        CompromissoRecorrente parcelado = new CompromissoRecorrente(20L, USER_ID, "Monitor", new BigDecimal("250.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 3, 10, true, LocalDate.of(2026, 11, 1));

        when(usuarioRepository.findByIdTelegram(TELEGRAM_ID)).thenReturn(Optional.of(usuario()));
        when(compromissoRepository.findByIdAndUsuarioId(20L, USER_ID)).thenReturn(Optional.of(parcelado));
        when(compromissoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CompromissoRecorrente result = atualizarUseCase.executar(new AtualizarCompromissoCommand(
                TELEGRAM_ID, 20L, "Monitor 4K", new BigDecimal("300.00"), 15, 5
        ));

        assertEquals("Monitor 4K", result.getDescricao());
        assertEquals(new BigDecimal("300.00"), result.getValor());
        assertEquals(15, result.getDiaVencimento());
        assertEquals(5, result.getParcelasRestantes());
        assertEquals(5, result.getParcelasTotais());
        verify(cachePort).invalidar(TELEGRAM_ID);
    }

    @Test
    void rejeitaParcelasRestantesEmCompromissoIndefinido() {
        CompromissoRecorrente fixo = new CompromissoRecorrente(10L, USER_ID, "Internet", new BigDecimal("120.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 15, true, LocalDate.of(2026, 1, 1));

        when(usuarioRepository.findByIdTelegram(TELEGRAM_ID)).thenReturn(Optional.of(usuario()));
        when(compromissoRepository.findByIdAndUsuarioId(10L, USER_ID)).thenReturn(Optional.of(fixo));

        assertThrows(RegraNegocioException.class, () -> atualizarUseCase.executar(
                new AtualizarCompromissoCommand(TELEGRAM_ID, 10L, null, null, null, 3)
        ));
    }
}
