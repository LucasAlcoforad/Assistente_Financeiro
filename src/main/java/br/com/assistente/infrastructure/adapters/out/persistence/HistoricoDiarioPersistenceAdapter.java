package br.com.assistente.infrastructure.adapters.out.persistence;

import br.com.assistente.domain.model.HistoricoDiario;
import br.com.assistente.domain.ports.out.HistoricoDiarioRepositoryPort;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.HistoricoDiarioEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.repository.SpringHistoricoDiarioJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class HistoricoDiarioPersistenceAdapter implements HistoricoDiarioRepositoryPort {

    private final SpringHistoricoDiarioJpaRepository jpaRepository;

    public HistoricoDiarioPersistenceAdapter(SpringHistoricoDiarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public HistoricoDiario save(HistoricoDiario historico) {
        Optional<HistoricoDiarioEntity> existente = jpaRepository.findByUsuarioIdAndDataReferencia(
                historico.getUsuarioId(), historico.getDataReferencia()
        );
        HistoricoDiarioEntity entity;
        if (existente.isPresent()) {
            entity = existente.get();
            entity.updateFromDomain(historico);
        } else {
            entity = HistoricoDiarioEntity.fromDomain(historico);
            entity.setId(null);
        }
        return jpaRepository.save(entity).toDomain();
    }

    @Override
    public Optional<HistoricoDiario> findByUsuarioIdAndDataReferencia(Long usuarioId, LocalDate dataReferencia) {
        return jpaRepository.findByUsuarioIdAndDataReferencia(usuarioId, dataReferencia)
                .map(HistoricoDiarioEntity::toDomain);
    }

    @Override
    public List<HistoricoDiario> listarPorUsuarioEPeriodo(Long usuarioId, LocalDate dataInicio, LocalDate dataFim) {
        return jpaRepository.findByUsuarioIdAndDataReferenciaBetweenOrderByDataReferenciaAsc(
                        usuarioId, dataInicio, dataFim
                )
                .stream()
                .map(HistoricoDiarioEntity::toDomain)
                .toList();
    }
}
