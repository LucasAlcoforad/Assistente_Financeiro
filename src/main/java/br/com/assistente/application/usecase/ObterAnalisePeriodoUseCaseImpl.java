package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.HistoricoDiario;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ObterAnalisePeriodoUseCase;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.HistoricoDiarioRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.service.NormalizadorTexto;
import br.com.assistente.domain.vo.AnalisePeriodo;
import br.com.assistente.domain.vo.AnalisePeriodo.DiaAnalise;
import br.com.assistente.domain.vo.AnalisePeriodo.FonteCategoria;
import br.com.assistente.domain.vo.AnalisePeriodo.ResumoMensal;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

@Service
public class ObterAnalisePeriodoUseCaseImpl implements ObterAnalisePeriodoUseCase {

    private static final String SEM_CATEGORIA = "Sem categoria";
    private static final BigDecimal CEM = new BigDecimal("100");

    private final ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final HistoricoDiarioRepositoryPort historicoDiarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final CalculadoraFinanceira calculadora;

    public ObterAnalisePeriodoUseCaseImpl(ProcessarLazyRolloverUseCase processarLazyRolloverUseCase,
                                          LancamentoRepositoryPort lancamentoRepository,
                                          HistoricoDiarioRepositoryPort historicoDiarioRepository,
                                          CompromissoRepositoryPort compromissoRepository,
                                          CalculadoraFinanceira calculadora) {
        this.processarLazyRolloverUseCase = processarLazyRolloverUseCase;
        this.lancamentoRepository = lancamentoRepository;
        this.historicoDiarioRepository = historicoDiarioRepository;
        this.compromissoRepository = compromissoRepository;
        this.calculadora = calculadora;
    }

    @Override
    public AnalisePeriodo executar(Long idTelegram, LocalDate dataInicio, LocalDate dataFim, LocalDate dataAtual) {
        if (idTelegram == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
        }

        LocalDate hoje = dataAtual != null ? dataAtual : LocalDate.now(FusoHorario.BRASILIA);
        YearMonth mesAtual = YearMonth.from(hoje);
        LocalDate inicio = dataInicio != null ? dataInicio : mesAtual.atDay(1);
        LocalDate fim = dataFim != null ? dataFim : mesAtual.atEndOfMonth();

        if (fim.isBefore(inicio)) {
            throw new RegraNegocioException("Data final não pode ser anterior à data inicial.");
        }

        Usuario usuario = processarLazyRolloverUseCase.executar(idTelegram, hoje);
        List<Lancamento> lancamentos = lancamentoRepository.listarPorPeriodo(
                usuario.getId(), inicio, fim, null, null, null
        );
        List<HistoricoDiario> historicos = historicoDiarioRepository.listarPorUsuarioEPeriodo(
                usuario.getId(), inicio, fim
        );

        Map<LocalDate, BigDecimal> entradasPorDia = new HashMap<>();
        Map<LocalDate, BigDecimal> saidasPorDia = new HashMap<>();
        Map<String, AcumuladorCategoria> mapaFontesEntrada = new HashMap<>();
        Map<String, AcumuladorCategoria> mapaFontesSaida = new HashMap<>();

        BigDecimal totalEntradas = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalSaidas = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal entradasMensais = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal entradasDiarias = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal saidasMensais = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal saidasDiarias = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        Map<YearMonth, BigDecimal> entradasPorMes = new TreeMap<>();
        Map<YearMonth, BigDecimal> saidasPorMes = new TreeMap<>();

        for (Lancamento l : lancamentos) {
            LocalDate dia = l.getDataLancamento().toLocalDate();
            YearMonth ym = YearMonth.from(dia);
            BigDecimal valor = l.getValor().setScale(2, RoundingMode.HALF_UP);
            String catExibicao = (l.getCategoria() == null || l.getCategoria().isBlank()) ? SEM_CATEGORIA : l.getCategoria().trim();
            String catChave = SEM_CATEGORIA.equals(catExibicao) ? SEM_CATEGORIA : NormalizadorTexto.normalizar(catExibicao);

            if (l.getTipoFluxo() == TipoFluxo.ENTRADA) {
                totalEntradas = totalEntradas.add(valor);
                if (l.getFrequencia() == Frequencia.MENSAL) {
                    entradasMensais = entradasMensais.add(valor);
                } else {
                    entradasDiarias = entradasDiarias.add(valor);
                }
                entradasPorDia.merge(dia, valor, BigDecimal::add);
                entradasPorMes.merge(ym, valor, BigDecimal::add);
                mapaFontesEntrada.computeIfAbsent(catChave, k -> new AcumuladorCategoria(catExibicao)).adicionar(valor);
            } else if (l.getTipoFluxo() == TipoFluxo.SAIDA) {
                totalSaidas = totalSaidas.add(valor);
                if (l.getFrequencia() == Frequencia.MENSAL) {
                    saidasMensais = saidasMensais.add(valor);
                } else {
                    saidasDiarias = saidasDiarias.add(valor);
                }
                saidasPorDia.merge(dia, valor, BigDecimal::add);
                saidasPorMes.merge(ym, valor, BigDecimal::add);
                mapaFontesSaida.computeIfAbsent(catChave, k -> new AcumuladorCategoria(catExibicao)).adicionar(valor);
            }
        }

        Map<LocalDate, HistoricoDiario> historicoPorDia = new HashMap<>();
        for (HistoricoDiario h : historicos) {
            historicoPorDia.put(h.getDataReferencia(), h);
        }

        TreeSet<LocalDate> datasOrdenadas = new TreeSet<>();
        datasOrdenadas.addAll(entradasPorDia.keySet());
        datasOrdenadas.addAll(saidasPorDia.keySet());
        datasOrdenadas.addAll(historicoPorDia.keySet());

        boolean incluiHoje = !hoje.isBefore(inicio) && !hoje.isAfter(fim);
        if (incluiHoje) {
            datasOrdenadas.add(hoje);
        }

        // Calcula cota ao vivo de hoje se o período inclui a data atual
        BigDecimal cotaHoje = null;
        if (incluiHoje) {
            List<CompromissoRecorrente> compromissos = compromissoRepository.listarAtivosPorUsuario(usuario.getId());
            BigDecimal saldoInicioHoje = usuario.getSaldoTotal()
                    .add(usuario.getTotalGastoHoje())
                    .subtract(usuario.getTotalGanhoHoje());
            BigDecimal saldoLivreHoje = calculadora.calcularSaldoLivre(saldoInicioHoje, compromissos, hoje);
            cotaHoje = calculadora.calcularCotaDiariaBase(saldoLivreHoje, calculadora.calcularDiasRestantesNoMes(hoje));
        }

        List<DiaAnalise> dias = new ArrayList<>();
        int totalDiasPrejuizo = 0;

        for (LocalDate data : datasOrdenadas) {
            BigDecimal entradas = entradasPorDia.getOrDefault(data, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal saidas = saidasPorDia.getOrDefault(data, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal fluxoLiquido = entradas.subtract(saidas).setScale(2, RoundingMode.HALF_UP);

            BigDecimal cotaInicial = null;
            BigDecimal gastoDiario = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal ganhoDiario = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal saldoDiarioFinal = null;
            BigDecimal saldoTotalFechamento = null;
            boolean estourouCota = false;

            if (data.equals(hoje) && cotaHoje != null) {
                cotaInicial = cotaHoje;
                gastoDiario = usuario.getTotalGastoHoje();
                ganhoDiario = usuario.getTotalGanhoHoje();
                saldoDiarioFinal = calculadora.calcularSaldoDiarioRestanteHoje(cotaHoje, gastoDiario, ganhoDiario);
                saldoTotalFechamento = usuario.getSaldoTotal();
                estourouCota = saldoDiarioFinal.compareTo(BigDecimal.ZERO) < 0;
            } else if (historicoPorDia.containsKey(data)) {
                HistoricoDiario h = historicoPorDia.get(data);
                cotaInicial = h.getCotaInicial();
                gastoDiario = h.getSaldoGastoDia();
                ganhoDiario = h.getSaldoGanhoDia();
                saldoDiarioFinal = h.getSaldoDiarioFinal();
                saldoTotalFechamento = h.getSaldoTotalFechamento();
                estourouCota = h.isEstourouCota();
            }

            if (estourouCota) {
                totalDiasPrejuizo++;
            }

            dias.add(new DiaAnalise(
                    data, entradas, saidas, fluxoLiquido,
                    cotaInicial, gastoDiario, ganhoDiario,
                    saldoDiarioFinal, saldoTotalFechamento, estourouCota
            ));
        }

        List<FonteCategoria> fontesEntrada = montarFontes(mapaFontesEntrada, totalEntradas);
        List<FonteCategoria> fontesSaida = montarFontes(mapaFontesSaida, totalSaidas);
        BigDecimal fluxoLiquidoPeriodo = totalEntradas.subtract(totalSaidas).setScale(2, RoundingMode.HALF_UP);

        TreeSet<YearMonth> mesesOrdenados = new TreeSet<>();
        mesesOrdenados.addAll(entradasPorMes.keySet());
        mesesOrdenados.addAll(saidasPorMes.keySet());
        List<ResumoMensal> resumoMensal = mesesOrdenados.stream()
                .map(ym -> {
                    BigDecimal ent = entradasPorMes.getOrDefault(ym, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal sai = saidasPorMes.getOrDefault(ym, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                    return new ResumoMensal(ym.toString(), ent, sai, ent.subtract(sai).setScale(2, RoundingMode.HALF_UP));
                })
                .toList();

        return new AnalisePeriodo(
                inicio, fim, totalEntradas, totalSaidas, fluxoLiquidoPeriodo,
                totalDiasPrejuizo, dias, fontesEntrada, fontesSaida,
                entradasMensais, entradasDiarias, saidasMensais, saidasDiarias, resumoMensal
        );
    }

    private List<FonteCategoria> montarFontes(Map<String, AcumuladorCategoria> mapa, BigDecimal totalGeral) {
        return mapa.entrySet().stream()
                .map(entry -> {
                    AcumuladorCategoria acc = entry.getValue();
                    BigDecimal total = acc.total.setScale(2, RoundingMode.HALF_UP);
                    BigDecimal percentual = totalGeral.compareTo(BigDecimal.ZERO) > 0
                            ? total.multiply(CEM).divide(totalGeral, 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                    return new FonteCategoria(acc.label, total, acc.quantidade, percentual);
                })
                .sorted(Comparator.comparing(FonteCategoria::total).reversed())
                .toList();
    }

    private static class AcumuladorCategoria {
        final String label;
        BigDecimal total = BigDecimal.ZERO;
        int quantidade = 0;

        AcumuladorCategoria(String label) {
            this.label = label;
        }

        void adicionar(BigDecimal valor) {
            this.total = this.total.add(valor);
            this.quantidade++;
        }
    }
}
