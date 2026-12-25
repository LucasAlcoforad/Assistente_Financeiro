package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface CriarCompromissoRecorrenteUseCase {

    CompromissoRecorrente executar(CriarCompromissoCommand command);

    record CriarCompromissoCommand(
            Long idTelegram,
            String descricao,
            String categoria,
            BigDecimal valor,
            TipoFluxo tipoFluxo,
            TipoRecorrencia tipoRecorrencia,
            Integer parcelasTotais,
            Integer diaVencimento,
            LocalDate dataInicio
    ) {
        public CriarCompromissoCommand(Long idTelegram, String descricao, BigDecimal valor, TipoFluxo tipoFluxo,
                                       TipoRecorrencia tipoRecorrencia, Integer parcelasTotais,
                                       Integer diaVencimento, LocalDate dataInicio) {
            this(idTelegram, descricao, null, valor, tipoFluxo, tipoRecorrencia, parcelasTotais, diaVencimento, dataInicio);
        }
    }
}
