package br.com.assistente.application.usecase;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.ResumoDiario;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ObterResumoDiarioUseCaseImpl implements ObterResumoDiarioUseCase {

    private final ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;
    private final CompromissoRepositoryPort compromissoRepository;
    private final CachePort cachePort;
    private final CalculadoraFinanceira calculadora;

    public ObterResumoDiarioUseCaseImpl(ProcessarLazyRolloverUseCase processarLazyRolloverUseCase,
                                        CompromissoRepositoryPort compromissoRepository,
                                        CachePort cachePort,
                                        CalculadoraFinanceira calculadora) {
        this.processarLazyRolloverUseCase = processarLazyRolloverUseCase;
        this.compromissoRepository = compromissoRepository;
        this.cachePort = cachePort;
        this.calculadora = calculadora;
    }

    @Override
    public ResumoDiario executar(Long idTelegram, LocalDate dataAtual) {
        LocalDate hoje = dataAtual != null ? dataAtual : LocalDate.now(FusoHorario.BRASILIA);

        Optional<ResumoDiario> cached = cachePort.obterResumo(idTelegram);
        if (cached.isPresent()) {
            ResumoDiario resumo = cached.get();
            if (hoje.equals(resumo.dataReferencia())) {
                return resumo;
            }
            cachePort.invalidar(idTelegram);
        }

        Usuario usuario = processarLazyRolloverUseCase.executar(idTelegram, hoje);
        List<CompromissoRecorrente> compromissos = compromissoRepository.listarAtivosPorUsuario(usuario.getId());

        BigDecimal totalProvisionadoSaidas = calculadora.calcularTotalProvisionadoSaidas(compromissos, hoje);
        BigDecimal receitasPrevistasMes = calculadora.calcularReceitasPrevistasMes(compromissos, hoje);
        BigDecimal saldoLivre = calculadora.calcularSaldoLivre(usuario.getSaldoTotal(), compromissos, hoje);
        BigDecimal saldoProjetadoFimMes = saldoLivre.add(receitasPrevistasMes);
        BigDecimal saldoInicioDia = usuario.getSaldoTotal()
                .add(usuario.getTotalGastoHoje())
                .subtract(usuario.getTotalGanhoHoje());
        BigDecimal saldoLivreInicioDia = calculadora.calcularSaldoLivre(saldoInicioDia, compromissos, hoje);
        int diasRestantes = calculadora.calcularDiasRestantesNoMes(hoje);
        BigDecimal cotaBase = calculadora.calcularCotaDiariaBase(saldoLivreInicioDia, diasRestantes);
        BigDecimal saldoRestanteHoje = calculadora.calcularSaldoDiarioRestanteHoje(
                cotaBase, usuario.getTotalGastoHoje(), usuario.getTotalGanhoHoje()
        );

        ResumoDiario resumo = new ResumoDiario(
                idTelegram,
                usuario.getSaldoTotal(),
                saldoLivre,
                cotaBase,
                saldoRestanteHoje,
                usuario.getTotalGastoHoje(),
                usuario.getTotalGanhoHoje(),
                diasRestantes,
                hoje,
                totalProvisionadoSaidas,
                receitasPrevistasMes,
                saldoProjetadoFimMes
        );

        cachePort.salvarResumo(idTelegram, resumo);
        return resumo;
    }
}
