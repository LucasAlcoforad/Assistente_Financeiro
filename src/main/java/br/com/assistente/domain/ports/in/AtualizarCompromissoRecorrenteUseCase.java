package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;

import java.math.BigDecimal;

public interface AtualizarCompromissoRecorrenteUseCase {

    CompromissoRecorrente executar(AtualizarCompromissoCommand command);

    record AtualizarCompromissoCommand(
            Long idTelegram,
            Long idCompromisso,
            String descricao,
            String categoria,
            BigDecimal valor,
            TipoFluxo tipoFluxo,
            TipoRecorrencia tipoRecorrencia,
            Integer parcelasTotais,
            Integer parcelasRestantes,
            Integer diaVencimento
    ) {
        public AtualizarCompromissoCommand(
                Long idTelegram,
                Long idCompromisso,
                String descricao,
                String categoria,
                BigDecimal valor,
                TipoFluxo tipoFluxo,
                TipoRecorrencia tipoRecorrencia,
                Integer parcelasTotais,
                Integer diaVencimento
        ) {
            this(idTelegram, idCompromisso, descricao, categoria, valor, tipoFluxo, tipoRecorrencia,
                    parcelasTotais, null, diaVencimento);
        }
    }
}
