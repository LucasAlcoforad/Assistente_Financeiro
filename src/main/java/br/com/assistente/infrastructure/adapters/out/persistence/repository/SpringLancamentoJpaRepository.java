package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.LancamentoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SpringLancamentoJpaRepository extends JpaRepository<LancamentoEntity, Long> {
    List<LancamentoEntity> findByUsuarioIdAndDataLancamentoGreaterThanEqualAndDataLancamentoLessThanOrderByDataLancamentoAsc(
            Long usuarioId,
            LocalDateTime inicio,
            LocalDateTime fim
    );

    @Query("""
            SELECT l FROM LancamentoEntity l
            WHERE l.usuarioId = :usuarioId
              AND l.dataLancamento >= :inicio
              AND l.dataLancamento < :fim
              AND (:tipoFluxo IS NULL OR l.tipoFluxo = :tipoFluxo)
              AND (:frequencia IS NULL OR l.frequencia = :frequencia)
              AND (:categoria IS NULL OR LOWER(l.categoria) = LOWER(:categoria))
            ORDER BY l.dataLancamento DESC
            """)
    List<LancamentoEntity> listarPorPeriodo(
            @Param("usuarioId") Long usuarioId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("tipoFluxo") TipoFluxo tipoFluxo,
            @Param("frequencia") Frequencia frequencia,
            @Param("categoria") String categoria
    );
}
