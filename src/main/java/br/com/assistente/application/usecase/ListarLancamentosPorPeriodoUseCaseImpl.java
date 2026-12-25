package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ListarLancamentosPorPeriodoUseCase;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.FusoHorario;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class ListarLancamentosPorPeriodoUseCaseImpl implements ListarLancamentosPorPeriodoUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final LancamentoRepositoryPort lancamentoRepository;

    public ListarLancamentosPorPeriodoUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                                  LancamentoRepositoryPort lancamentoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.lancamentoRepository = lancamentoRepository;
    }

    @Override
    public List<Lancamento> executar(FiltroLancamentosCommand command) {
        if (command == null || command.idTelegram() == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        YearMonth mesAtual = YearMonth.now(FusoHorario.BRASILIA);
        LocalDate inicio = command.dataInicio() != null ? command.dataInicio() : mesAtual.atDay(1);
        LocalDate fim = command.dataFim() != null ? command.dataFim() : mesAtual.atEndOfMonth();

        if (fim.isBefore(inicio)) {
            throw new RegraNegocioException("Data final não pode ser anterior à data inicial.");
        }

        String categoria = (command.categoria() == null || command.categoria().isBlank()) ? null : command.categoria().trim();
        return lancamentoRepository.listarPorPeriodo(
                usuario.getId(), inicio, fim, command.tipoFluxo(), command.frequencia(), categoria
        );
    }
}
