package br.com.assistente.application;

import br.com.assistente.application.usecase.ObterAnalisePeriodoUseCaseImpl;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.HistoricoDiario;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.HistoricoDiarioRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.vo.AnalisePeriodo;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ObterAnalisePeriodoUseCaseTest {

    @Mock
    private ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;
    @Mock
    private LancamentoRepositoryPort lancamentoRepository;
    @Mock
    private HistoricoDiarioRepositoryPort historicoDiarioRepository;
    @Mock
    private CompromissoRepositoryPort compromissoRepository;

    private final CalculadoraFinanceira calculadora = new CalculadoraFinanceira();
    private ObterAnalisePeriodoUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new ObterAnalisePeriodoUseCaseImpl(
                processarLazyRolloverUseCase, lancamentoRepository,
                historicoDiarioRepository, compromissoRepository, calculadora
        );
    }

    @Test
    void deveConsolidarFluxoDeCaixaDiasDePrejuizoEFontesPorCategoria() {
        LocalDate hoje = LocalDate.of(2026, 12, 25);
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 31);

        // Usuario hoje com saldo 1000, gastou 30 hoje (cota inicio dia = (1030)/7 = 147.14 -> nao estourou hoje)
        Usuario usuario = new Usuario(1L, 123L, "Lucas", new BigDecimal("1000.00"), hoje,
                new BigDecimal("30.00"), BigDecimal.ZERO);

        List<Lancamento> lancamentos = List.of(
                new Lancamento(1L, 1L, TipoFluxo.ENTRADA, Frequencia.MENSAL, new BigDecimal("4000.00"),
                        "Salário", "Salário", LocalDateTime.of(2026, 12, 5, 9, 0), null),
                new Lancamento(2L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO, new BigDecimal("150.00"),
                        "Jantar", "Alimentação", LocalDateTime.of(2026, 12, 20, 20, 0), null),
                new Lancamento(3L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO, new BigDecimal("30.00"),
                        "Almoço", "Alimentação", LocalDateTime.of(2026, 12, 25, 12, 0), null),
                new Lancamento(4L, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO, new BigDecimal("20.00"),
                        "Uber", null, LocalDateTime.of(2026, 12, 20, 22, 0), null)
        );

        // Dia 20/12 teve cota 100 e gastou 170 -> estourou cota (prejuizo!)
        HistoricoDiario histDia20 = new HistoricoDiario(
                1L, 1L, LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), new BigDecimal("170.00"), BigDecimal.ZERO, new BigDecimal("1030.00")
        );

        when(processarLazyRolloverUseCase.executar(123L, hoje)).thenReturn(usuario);
        when(lancamentoRepository.listarPorPeriodo(1L, inicio, fim, null, null, null)).thenReturn(lancamentos);
        when(historicoDiarioRepository.listarPorUsuarioEPeriodo(1L, inicio, fim)).thenReturn(List.of(histDia20));
        when(compromissoRepository.listarAtivosPorUsuario(1L)).thenReturn(List.of());

        AnalisePeriodo analise = useCase.executar(123L, inicio, fim, hoje);

        assertThat(analise.totalEntradas()).isEqualByComparingTo("4000.00");
        assertThat(analise.totalSaidas()).isEqualByComparingTo("200.00");
        assertThat(analise.fluxoLiquidoPeriodo()).isEqualByComparingTo("3800.00");
        assertThat(analise.totalDiasPrejuizo()).isEqualTo(1);

        assertThat(analise.fontesEntrada()).hasSize(1);
        assertThat(analise.fontesEntrada().getFirst().categoria()).isEqualTo("Salário");
        assertThat(analise.fontesEntrada().getFirst().percentual()).isEqualByComparingTo("100.00");

        // Saidas: Alimentação = 180 (90%), Sem categoria = 20 (10%)
        assertThat(analise.fontesSaida()).hasSize(2);
        assertThat(analise.fontesSaida().get(0).categoria()).isEqualTo("Alimentação");
        assertThat(analise.fontesSaida().get(0).total()).isEqualByComparingTo("180.00");
        assertThat(analise.fontesSaida().get(0).percentual()).isEqualByComparingTo("90.00");
        assertThat(analise.fontesSaida().get(1).categoria()).isEqualTo("Sem categoria");
        assertThat(analise.fontesSaida().get(1).percentual()).isEqualByComparingTo("10.00");
    }

    @Test
    void deveRejeitarDataFinalAnteriorADataInicial() {
        assertThatThrownBy(() -> useCase.executar(123L, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 25)))
                .isInstanceOf(RegraNegocioException.class);
    }
}
