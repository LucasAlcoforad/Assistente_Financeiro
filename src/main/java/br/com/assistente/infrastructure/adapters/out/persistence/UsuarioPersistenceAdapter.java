package br.com.assistente.infrastructure.adapters.out.persistence;

import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.UsuarioEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.repository.SpringUsuarioJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final SpringUsuarioJpaRepository jpaRepository;

    public UsuarioPersistenceAdapter(SpringUsuarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Usuario> findByIdTelegram(Long idTelegram) {
        return jpaRepository.findByIdTelegram(idTelegram).map(UsuarioEntity::toDomain);
    }

    @Override
    @Transactional
    public Usuario save(Usuario usuario) {
        UsuarioEntity entity;
        if (usuario.getId() != null) {
            Optional<UsuarioEntity> byId = jpaRepository.findById(usuario.getId());
            if (byId.isPresent()) {
                entity = byId.get();
                entity.updateFromDomain(usuario);
                return jpaRepository.save(entity).toDomain();
            }
        }
        Optional<UsuarioEntity> existing = jpaRepository.findByIdTelegram(usuario.getIdTelegram());
        if (existing.isPresent()) {
            entity = existing.get();
            entity.updateFromDomain(usuario);
        } else {
            entity = UsuarioEntity.fromDomain(usuario);
            entity.setId(null);
        }
        return jpaRepository.save(entity).toDomain();
    }
}
