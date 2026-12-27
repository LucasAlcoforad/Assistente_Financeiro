package br.com.assistente.domain.ports.in;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface AjustarSaldoUsuarioUseCase {

    ResultadoAjusteSaldo executar(AjustarSaldoCommand command);

    record AjustarSaldoCommand(
            Long idTelegram,
            BigDecimal novoSaldoTotal,
            String motivo,
            LocalDate dataAtual
    ) {
        public AjustarSaldoCommand(Long idTelegram, BigDecimal novoSaldoTotal, String motivo) {
            this(idTelegram, novoSaldoTotal, motivo, null);
        }
    }

    record ResultadoAjusteSaldo(
            Usuario usuario,
            Lancamento lancamentoAjuste
    ) {
    }
}
