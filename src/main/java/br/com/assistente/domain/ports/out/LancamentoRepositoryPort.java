package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LancamentoRepositoryPort {
    Lancamento save(Lancamento lancamento);

    Optional<Lancamento> findById(Long id);

    void deleteById(Long id);

    List<Lancamento> listarPorUsuarioEData(Long usuarioId, LocalDate data);

    List<Lancamento> listarPorPeriodo(Long usuarioId, LocalDate dataInicio, LocalDate dataFim,
                                      TipoFluxo tipoFluxo, Frequencia frequencia, String categoria);
}
