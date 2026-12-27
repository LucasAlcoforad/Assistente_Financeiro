package br.com.assistente.application;

import br.com.assistente.application.usecase.ObterResumoDiarioUseCaseImpl;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.vo.ResumoDiario;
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
class ObterResumoDiarioUseCaseTest {

    @Mock
    private ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;

    @Mock
    private CompromissoRepositoryPort compromissoRepository;

    @Mock
    private CachePort cachePort;

    private final CalculadoraFinanceira calculadora = new CalculadoraFinanceira();
    private ObterResumoDiarioUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new ObterResumoDiarioUseCaseImpl(processarLazyRolloverUseCase, compromissoRepository, cachePort, calculadora);
    }

    @Test
    @DisplayName("Deve retornar resumo do cache se estiver presente e a data de referência for a de hoje (Cache Hit)")
    void deveRetornarResumoDoCacheSeExistirParaHoje() {
        Long idTelegram = 123456L;
        LocalDate hoje = LocalDate.of(2026, 11, 14);
        ResumoDiario resumoEmCache = new ResumoDiario(
                idTelegram, new BigDecimal("2500.00"), new BigDecimal("1800.00"),
                new BigDecimal("105.88"), new BigDecimal("75.88"), new BigDecimal("30.00"),
                BigDecimal.ZERO, 17, hoje
        );

        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.of(resumoEmCache));

        ResumoDiario resultado = useCase.executar(idTelegram, hoje);

        assertThat(resultado).isEqualTo(resumoEmCache);
        verifyNoInteractions(processarLazyRolloverUseCase);
        verifyNoInteractions(compromissoRepository);
    }

    @Test
    @DisplayName("Deve invalidar cache e recalcular quando cache tiver data desatualizada (ontem)")
    void deveInvalidarCacheQuandoDataReferenciaForDeOntem() {
        Long idTelegram = 123456L;
        LocalDate ontem = LocalDate.of(2026, 11, 13);
        LocalDate hoje = LocalDate.of(2026, 11, 14);

        ResumoDiario resumoOntem = new ResumoDiario(
                idTelegram, new BigDecimal("2500.00"), new BigDecimal("1800.00"),
                new BigDecimal("105.88"), new BigDecimal("75.88"), new BigDecimal("30.00"),
                BigDecimal.ZERO, 18, ontem
        );

        Usuario usuarioHoje = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("2500.00"), hoje,
                BigDecimal.ZERO, BigDecimal.ZERO);

        CompromissoRecorrente aluguel = new CompromissoRecorrente(
                10L, 1L, "Aluguel", new BigDecimal("700.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 20, true, LocalDate.of(2026, 1, 1)
        );

        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.of(resumoOntem));
        when(processarLazyRolloverUseCase.executar(idTelegram, hoje)).thenReturn(usuarioHoje);
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of(aluguel));

        ResumoDiario resultado = useCase.executar(idTelegram, hoje);

        verify(cachePort).invalidar(idTelegram);
        verify(processarLazyRolloverUseCase).executar(idTelegram, hoje);
        assertThat(resultado.dataReferencia()).isEqualTo(hoje);
        assertThat(resultado.diasRestantesMes()).isEqualTo(17);
        assertThat(resultado.totalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(cachePort).salvarResumo(idTelegram, resultado);
    }

    @Test
    @DisplayName("Deve calcular resumo a partir do banco e atualizar cache se cache miss")
    void deveCalcularResumoQuandoNaoEstiverEmCache() {
        Long idTelegram = 123456L;
        LocalDate hoje = LocalDate.of(2026, 11, 14); // Novembro tem 30 dias -> 17 dias restantes

        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("2500.00"), hoje,
                new BigDecimal("30.00"), BigDecimal.ZERO);

        CompromissoRecorrente aluguel = new CompromissoRecorrente(
                10L, 1L, "Aluguel", new BigDecimal("700.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 20, true, LocalDate.of(2026, 1, 1)
        );

        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.empty());
        when(processarLazyRolloverUseCase.executar(idTelegram, hoje)).thenReturn(usuario);
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of(aluguel));

        ResumoDiario resultado = useCase.executar(idTelegram, hoje);

        // Saldo livre atual: 2500 - 700 = 1800.00
        // Saldo de abertura do dia: 2500 + 30 = 2530.00 -> Saldo livre início do dia: 2530 - 700 = 1830.00
        // Cota base: 1830 / 17 = 107.65
        // Saldo restante: 107.65 - 30.00 = 77.65
        assertThat(resultado.saldoTotal()).isEqualByComparingTo(new BigDecimal("2500.00"));
        assertThat(resultado.saldoLivre()).isEqualByComparingTo(new BigDecimal("1800.00"));
        assertThat(resultado.cotaDiariaBase()).isEqualByComparingTo(new BigDecimal("107.65"));
        assertThat(resultado.saldoDiarioRestanteHoje()).isEqualByComparingTo(new BigDecimal("77.65"));
        assertThat(resultado.totalGastoHoje()).isEqualByComparingTo(new BigDecimal("30.00"));
        assertThat(resultado.diasRestantesMes()).isEqualTo(17);

        verify(cachePort).salvarResumo(idTelegram, resultado);
    }

    @Test
    @DisplayName("Não deve descontar em dobro gasto DIARIO no último dia do mês")
    void naoDeveDescontarEmDobroGastoDiarioNoUltimoDiaDoMes() {
        Long idTelegram = 123456L;
        LocalDate ultimoDiaMes = LocalDate.of(2026, 12, 31); // 1 dia restante

        // Tinha 100.00, gastou 50.00 DIARIO -> saldoTotal = 50.00, totalGastoHoje = 50.00
        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("50.00"), ultimoDiaMes,
                new BigDecimal("50.00"), BigDecimal.ZERO);

        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.empty());
        when(processarLazyRolloverUseCase.executar(idTelegram, ultimoDiaMes)).thenReturn(usuario);
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of());

        ResumoDiario resultado = useCase.executar(idTelegram, ultimoDiaMes);

        assertThat(resultado.saldoTotal()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(resultado.saldoLivre()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(resultado.cotaDiariaBase()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(resultado.saldoDiarioRestanteHoje()).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    @DisplayName("Não deve somar em dobro ganho DIARIO no último dia do mês")
    void naoDeveSomarEmDobroGanhoDiarioNoUltimoDiaDoMes() {
        Long idTelegram = 123456L;
        LocalDate ultimoDiaMes = LocalDate.of(2026, 12, 31); // 1 dia restante

        // Tinha 100.00, ganhou 100.00 DIARIO -> saldoTotal = 200.00, totalGanhoHoje = 100.00
        Usuario usuario = new Usuario(1L, idTelegram, "Lucas", new BigDecimal("200.00"), ultimoDiaMes,
                BigDecimal.ZERO, new BigDecimal("100.00"));

        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.empty());
        when(processarLazyRolloverUseCase.executar(idTelegram, ultimoDiaMes)).thenReturn(usuario);
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of());

        ResumoDiario resultado = useCase.executar(idTelegram, ultimoDiaMes);

        assertThat(resultado.saldoTotal()).isEqualByComparingTo(new BigDecimal("200.00"));
        assertThat(resultado.cotaDiariaBase()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(resultado.saldoDiarioRestanteHoje()).isEqualByComparingTo(new BigDecimal("200.00"));
    }

    @Test
    @DisplayName("Lança exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoEncontrado() {
        Long idTelegram = 999L;
        when(cachePort.obterResumo(idTelegram)).thenReturn(Optional.empty());
        when(processarLazyRolloverUseCase.executar(eq(idTelegram), any())).thenThrow(new UsuarioNaoEncontradoException(idTelegram));

        assertThatThrownBy(() -> useCase.executar(idTelegram, LocalDate.now()))
                .isInstanceOf(UsuarioNaoEncontradoException.class);
    }
}
