package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.infrastructure.adapters.out.persistence.entity.LancamentoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SpringLancamentoJpaRepository extends JpaRepository<LancamentoEntity, Long> {
    List<LancamentoEntity> findByUsuarioIdAndDataLancamentoGreaterThanEqualAndDataLancamentoLessThanOrderByDataLancamentoAsc(
            Long usuarioId,
            LocalDateTime inicio,
            LocalDateTime fim
    );
}
