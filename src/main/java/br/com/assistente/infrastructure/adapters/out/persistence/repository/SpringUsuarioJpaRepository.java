package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.infrastructure.adapters.out.persistence.entity.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringUsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {
    Optional<UsuarioEntity> findByIdTelegram(Long idTelegram);
}
