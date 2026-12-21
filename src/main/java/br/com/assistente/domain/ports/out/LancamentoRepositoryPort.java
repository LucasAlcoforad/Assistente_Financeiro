package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.model.Lancamento;

import java.time.LocalDate;
import java.util.List;

public interface LancamentoRepositoryPort {
    Lancamento save(Lancamento lancamento);
    List<Lancamento> listarPorUsuarioEData(Long usuarioId, LocalDate data);
}
