package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.infrastructure.adapters.out.persistence.entity.HistoricoDiarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SpringHistoricoDiarioJpaRepository extends JpaRepository<HistoricoDiarioEntity, Long> {
    Optional<HistoricoDiarioEntity> findByUsuarioIdAndDataReferencia(Long usuarioId, LocalDate dataReferencia);

    List<HistoricoDiarioEntity> findByUsuarioIdAndDataReferenciaBetweenOrderByDataReferenciaAsc(
            Long usuarioId,
            LocalDate inicio,
            LocalDate fim
    );
}
