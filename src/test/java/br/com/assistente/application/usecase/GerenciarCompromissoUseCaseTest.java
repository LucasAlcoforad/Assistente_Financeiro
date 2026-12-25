package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GerenciarCompromissoUseCaseTest {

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

    @Test
    void deveAtualizarCompromissoEInvalidarCache() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 25));
        CompromissoRecorrente existente = new CompromissoRecorrente(
                10L, 1L, "Internet", "Moradia", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 15, true, LocalDate.of(2026, 1, 1)
        );

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(compromissoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        CompromissoRecorrente salvo = atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Internet Fibra", "Casa", new BigDecimal("130.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, 20
        ));

        assertThat(salvo.getDescricao()).isEqualTo("Internet Fibra");
        assertThat(salvo.getCategoria()).isEqualTo("Casa");
        assertThat(salvo.getValor()).isEqualByComparingTo("130.00");
        assertThat(salvo.getDiaVencimento()).isEqualTo(20);
        verify(cachePort).invalidar(123L);
    }

    @Test
    void deveDesativarCompromissoSemApagarHistorico() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 25));
        CompromissoRecorrente existente = new CompromissoRecorrente(
                10L, 1L, "Streaming", "Lazer", new BigDecimal("50.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 15, true, LocalDate.of(2026, 1, 1)
        );

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.findById(10L)).thenReturn(Optional.of(existente));

        desativarUseCase.executar(123L, 10L);

        assertThat(existente.isAtivo()).isFalse();
        verify(compromissoRepository).save(existente);
        verify(cachePort).invalidar(123L);
    }

    @Test
    void deveLancarNotFoundQuandoCompromissoPertenceAOutroUsuario() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 25));
        CompromissoRecorrente deOutro = new CompromissoRecorrente(
                99L, 2L, "Alheio", null, new BigDecimal("50.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 10, true, LocalDate.of(2026, 1, 1)
        );

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.findById(99L)).thenReturn(Optional.of(deOutro));

        assertThatThrownBy(() -> desativarUseCase.executar(123L, 99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
