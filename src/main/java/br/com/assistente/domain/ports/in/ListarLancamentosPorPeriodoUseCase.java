package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;

import java.time.LocalDate;
import java.util.List;

public interface ListarLancamentosPorPeriodoUseCase {

    List<Lancamento> executar(FiltroLancamentosCommand command);

    record FiltroLancamentosCommand(
            Long idTelegram,
            LocalDate dataInicio,
            LocalDate dataFim,
            TipoFluxo tipoFluxo,
            Frequencia frequencia,
            String categoria
    ) {
    }
}
