package br.com.assistente.application;

import br.com.assistente.application.usecase.RegistrarUsuarioUseCaseImpl;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase.RegistrarUsuarioCommand;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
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
class RegistrarUsuarioUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    @Mock
    private CachePort cachePort;

    private RegistrarUsuarioUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new RegistrarUsuarioUseCaseImpl(usuarioRepository, cachePort);
    }

    @Test
    void deveRegistrarNovoUsuarioComSaldoInicialEInvalidarCache() {
        when(usuarioRepository.findByIdTelegram(100L)).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            return new Usuario(1L, u.getIdTelegram(), u.getNome(), u.getSaldoTotal(), u.getDataReferencia());
        });

        Usuario salvo = useCase.executar(new RegistrarUsuarioCommand(100L, "Lucas", new BigDecimal("2500.00")));

        assertThat(salvo.getId()).isEqualTo(1L);
        assertThat(salvo.getNome()).isEqualTo("Lucas");
        assertThat(salvo.getSaldoTotal()).isEqualByComparingTo("2500.00");
        verify(cachePort).invalidar(100L);
    }

    @Test
    void deveManterSaldoAtualAoAtualizarUsuarioSemInformarNovoSaldo() {
        Usuario existente = new Usuario(
                5L, 200L, "Antigo", new BigDecimal("1800.00"),
                LocalDate.of(2026, 11, 14), new BigDecimal("40.00"), BigDecimal.ZERO
        );
        when(usuarioRepository.findByIdTelegram(200L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario salvo = useCase.executar(new RegistrarUsuarioCommand(200L, "Novo Nome", null));

        assertThat(salvo.getId()).isEqualTo(5L);
        assertThat(salvo.getNome()).isEqualTo("Novo Nome");
        assertThat(salvo.getSaldoTotal()).isEqualByComparingTo("1800.00");
        assertThat(salvo.getTotalGastoHoje()).isEqualByComparingTo("40.00");
        verify(cachePort).invalidar(200L);
    }

    @Test
    void deveRejeitarNomeEmBrancoOuIdTelegramInvalido() {
        assertThatThrownBy(() -> useCase.executar(new RegistrarUsuarioCommand(100L, "   ", BigDecimal.TEN)))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> useCase.executar(new RegistrarUsuarioCommand(0L, "Lucas", BigDecimal.TEN)))
                .isInstanceOf(RegraNegocioException.class);
    }
}
