package br.com.assistente.domain.ports.out;

import br.com.assistente.domain.vo.ResumoDiario;

import java.util.Optional;

public interface CachePort {
    Optional<ResumoDiario> obterResumo(Long idTelegram);
    void salvarResumo(Long idTelegram, ResumoDiario resumo);
    void invalidar(Long idTelegram);
}
