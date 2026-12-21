package br.com.assistente.infrastructure.adapters.out.persistence;

import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.LancamentoEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.repository.SpringLancamentoJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class LancamentoPersistenceAdapter implements LancamentoRepositoryPort {

    private final SpringLancamentoJpaRepository jpaRepository;

    public LancamentoPersistenceAdapter(SpringLancamentoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public Lancamento save(Lancamento lancamento) {
        LancamentoEntity entity;
        if (lancamento.getId() != null) {
            Optional<LancamentoEntity> existing = jpaRepository.findById(lancamento.getId());
            if (existing.isPresent()) {
                entity = existing.get();
                entity.updateFromDomain(lancamento);
            } else {
                entity = LancamentoEntity.fromDomain(lancamento);
                entity.setId(null);
            }
        } else {
            entity = LancamentoEntity.fromDomain(lancamento);
        }
        return jpaRepository.save(entity).toDomain();
    }

    @Override
    public List<Lancamento> listarPorUsuarioEData(Long usuarioId, LocalDate data) {
        LocalDateTime inicio = data.atStartOfDay();
        LocalDateTime fim = data.plusDays(1).atStartOfDay();
        return jpaRepository
                .findByUsuarioIdAndDataLancamentoGreaterThanEqualAndDataLancamentoLessThanOrderByDataLancamentoAsc(
                        usuarioId, inicio, fim
                )
                .stream()
                .map(LancamentoEntity::toDomain)
                .toList();
    }
}
