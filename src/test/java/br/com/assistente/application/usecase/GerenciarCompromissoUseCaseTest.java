package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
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

    @Test
    void deveAjustarParcelasRestantesPeloDeltaAoAumentarOuDiminuirParcelasTotais() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 25));
        // 10 parcelas totais, 7 restantes (3 já pagas)
        CompromissoRecorrente existente = new CompromissoRecorrente(
                10L, 1L, "Notebook", "Eletronicos", new BigDecimal("250.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 10, 7, 29, true, LocalDate.of(2026, 9, 29)
        );

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(compromissoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        // Aumentou 10 -> 12 (+2): restantes deve ir 7 -> 9
        CompromissoRecorrente aumentado = atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Notebook 12x", "Eletronicos", new BigDecimal("200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 12, null, 29
        ));
        assertThat(aumentado.getParcelasTotais()).isEqualTo(12);
        assertThat(aumentado.getParcelasRestantes()).isEqualTo(9);
        assertThat(aumentado.isAtivo()).isTrue();

        // Diminuiu 10 -> 8 (-2): restantes deve ir 7 -> 5
        CompromissoRecorrente diminuido = atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Notebook 8x", "Eletronicos", new BigDecimal("300.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 8, null, 29
        ));
        assertThat(diminuido.getParcelasTotais()).isEqualTo(8);
        assertThat(diminuido.getParcelasRestantes()).isEqualTo(5);
    }

    @Test
    void deveRespeitarParcelasRestantesQuandoInformadoExplicitamenteNaMesmaChamada() {
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 12, 25));
        CompromissoRecorrente existente = new CompromissoRecorrente(
                10L, 1L, "Notebook", "Eletronicos", new BigDecimal("250.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 10, 7, 29, true, LocalDate.of(2026, 9, 29)
        );

        when(usuarioRepository.findByIdTelegram(123L)).thenReturn(Optional.of(usuario));
        when(compromissoRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(compromissoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        CompromissoRecorrente atualizado = atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Notebook renegociado", "Eletronicos", new BigDecimal("200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 12, 4, 29
        ));
        assertThat(atualizado.getParcelasTotais()).isEqualTo(12);
        assertThat(atualizado.getParcelasRestantes()).isEqualTo(4);

        // Rejeita parcelasRestantes > parcelasTotais
        assertThatThrownBy(() -> atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Notebook invalido", "Eletronicos", new BigDecimal("200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 12, 13, 29
        ))).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void deveRejeitarAtualizacaoIndefinidoComParcelasInformadas() {
        assertThatThrownBy(() -> atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Internet", "Casa", new BigDecimal("130.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, 5, null, 20
        )))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("INDEFINIDO não deve informar parcelas");

        assertThatThrownBy(() -> atualizarUseCase.executar(new AtualizarCompromissoCommand(
                123L, 10L, "Internet", "Casa", new BigDecimal("130.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, 2, 20
        )))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("INDEFINIDO não deve informar parcelas");
    }
}
