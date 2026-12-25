package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;

public interface AtualizarLancamentoUseCase {

    Lancamento executar(AtualizarLancamentoCommand command);

    record AtualizarLancamentoCommand(
            Long idTelegram,
            Long idLancamento,
            BigDecimal valor,
            TipoFluxo tipoFluxo,
            Frequencia frequencia,
            String descricao,
            String categoria
    ) {
    }
}
