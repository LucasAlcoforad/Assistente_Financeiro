package br.com.assistente.infrastructure.adapters.out.persistence;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.CompromissoRecorrenteEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.repository.SpringCompromissoJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class CompromissoPersistenceAdapter implements CompromissoRepositoryPort {

    private final SpringCompromissoJpaRepository jpaRepository;

    public CompromissoPersistenceAdapter(SpringCompromissoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<CompromissoRecorrente> listarAtivosPorUsuario(Long usuarioId) {
        return jpaRepository.findByUsuarioIdAndAtivoTrueOrderByDiaVencimentoAscIdAsc(usuarioId)
                .stream()
                .map(CompromissoRecorrenteEntity::toDomain)
                .toList();
    }

    @Override
    public List<CompromissoRecorrente> listarTodosPorUsuario(Long usuarioId) {
        return jpaRepository.findByUsuarioIdOrderByDiaVencimentoAscIdAsc(usuarioId)
                .stream()
                .map(CompromissoRecorrenteEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<CompromissoRecorrente> findById(Long id) {
        return jpaRepository.findById(id).map(CompromissoRecorrenteEntity::toDomain);
    }

    @Override
    @Transactional
    public CompromissoRecorrente save(CompromissoRecorrente compromisso) {
        CompromissoRecorrenteEntity entity;
        if (compromisso.getId() != null) {
            Optional<CompromissoRecorrenteEntity> existing = jpaRepository.findById(compromisso.getId());
            if (existing.isPresent()) {
                entity = existing.get();
                entity.updateFromDomain(compromisso);
            } else {
                entity = CompromissoRecorrenteEntity.fromDomain(compromisso);
                entity.setId(null);
            }
        } else {
            entity = CompromissoRecorrenteEntity.fromDomain(compromisso);
        }
        return jpaRepository.save(entity).toDomain();
    }
}
