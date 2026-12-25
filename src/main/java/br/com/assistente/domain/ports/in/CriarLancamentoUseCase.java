package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface CriarLancamentoUseCase {

    Lancamento executar(CriarLancamentoCommand command);

    record CriarLancamentoCommand(
            Long idTelegram,
            BigDecimal valor,
            TipoFluxo tipoFluxo,
            Frequencia frequencia,
            String descricao,
            String categoria,
            Long idCompromissoOrigem,
            LocalDate dataAtual
    ) {
        public CriarLancamentoCommand(Long idTelegram, BigDecimal valor, TipoFluxo tipoFluxo, Frequencia frequencia,
                                      String descricao, Long idCompromissoOrigem, LocalDate dataAtual) {
            this(idTelegram, valor, tipoFluxo, frequencia, descricao, null, idCompromissoOrigem, dataAtual);
        }
    }
}
