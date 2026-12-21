package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.infrastructure.adapters.out.persistence.entity.CompromissoRecorrenteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringCompromissoJpaRepository extends JpaRepository<CompromissoRecorrenteEntity, Long> {
    List<CompromissoRecorrenteEntity> findByUsuarioIdAndAtivoTrue(Long usuarioId);
}
