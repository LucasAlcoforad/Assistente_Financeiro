package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.HistoricoDiario;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HistoricoDiarioRepositoryPort {
    HistoricoDiario save(HistoricoDiario historico);

    Optional<HistoricoDiario> findByUsuarioIdAndDataReferencia(Long usuarioId, LocalDate dataReferencia);

    List<HistoricoDiario> listarPorUsuarioEPeriodo(Long usuarioId, LocalDate dataInicio, LocalDate dataFim);
}
