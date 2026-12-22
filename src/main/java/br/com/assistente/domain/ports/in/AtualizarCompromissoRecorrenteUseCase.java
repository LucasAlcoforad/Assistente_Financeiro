package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.CompromissoRecorrente;

import java.math.BigDecimal;

public interface AtualizarCompromissoRecorrenteUseCase {

    CompromissoRecorrente executar(AtualizarCompromissoCommand command);

    record AtualizarCompromissoCommand(
            Long idTelegram,
            Long compromissoId,
            String descricao,
            BigDecimal valor,
            Integer diaVencimento,
            Integer parcelasRestantes
    ) {
    }
}
