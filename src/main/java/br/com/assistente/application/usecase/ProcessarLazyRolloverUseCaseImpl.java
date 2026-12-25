package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.HistoricoDiario;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.HistoricoDiarioRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.vo.FusoHorario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class ProcessarLazyRolloverUseCaseImpl implements ProcessarLazyRolloverUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final HistoricoDiarioRepositoryPort historicoDiarioRepository;
    private final CachePort cachePort;
    private final CalculadoraFinanceira calculadora;

    public ProcessarLazyRolloverUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                            CompromissoRepositoryPort compromissoRepository,
                                            LancamentoRepositoryPort lancamentoRepository,
                                            HistoricoDiarioRepositoryPort historicoDiarioRepository,
                                            CachePort cachePort,
                                            CalculadoraFinanceira calculadora) {
        this.usuarioRepository = usuarioRepository;
        this.compromissoRepository = compromissoRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.historicoDiarioRepository = historicoDiarioRepository;
        this.cachePort = cachePort;
        this.calculadora = calculadora;
    }

    @Override
    @Transactional
    public Usuario executar(Long idTelegram, LocalDate dataAtual) {
        LocalDate hoje = dataAtual != null ? dataAtual : LocalDate.now(FusoHorario.BRASILIA);

        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        if (!hoje.isAfter(usuario.getDataReferencia())) {
            return usuario;
        }

        List<CompromissoRecorrente> compromissos = compromissoRepository.listarAtivosPorUsuario(usuario.getId());

        // Grava o fechamento real do dia que está encerrando antes de zerar os acumuladores
        LocalDate dataEncerrada = usuario.getDataReferencia();
        BigDecimal saldoInicioDia = usuario.getSaldoTotal()
                .add(usuario.getTotalGastoHoje())
                .subtract(usuario.getTotalGanhoHoje());
        BigDecimal saldoLivreInicioDia = calculadora.calcularSaldoLivre(saldoInicioDia, compromissos, dataEncerrada);
        int diasRestantesDia = calculadora.calcularDiasRestantesNoMes(dataEncerrada);
        BigDecimal cotaInicialDia = calculadora.calcularCotaDiariaBase(saldoLivreInicioDia, diasRestantesDia);

        historicoDiarioRepository.save(new HistoricoDiario(
                null,
                usuario.getId(),
                dataEncerrada,
                cotaInicialDia,
                usuario.getTotalGastoHoje(),
                usuario.getTotalGanhoHoje(),
                usuario.getSaldoTotal()
        ));

        List<Lancamento> liquidacoes = usuario.processarRolloverComLiquidacoes(hoje, compromissos);

        for (Lancamento lancamento : liquidacoes) {
            lancamentoRepository.save(lancamento);
        }
        if (compromissos != null) {
            for (CompromissoRecorrente compromisso : compromissos) {
                compromissoRepository.save(compromisso);
            }
        }
        usuario = usuarioRepository.save(usuario);
        cachePort.invalidar(idTelegram);

        return usuario;
    }
}
