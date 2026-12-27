package br.com.assistente.infrastructure.adapters.out.persistence.repository;

import br.com.assistente.infrastructure.adapters.out.persistence.entity.CompromissoRecorrenteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpringCompromissoJpaRepository extends JpaRepository<CompromissoRecorrenteEntity, Long> {
    List<CompromissoRecorrenteEntity> findByUsuarioIdAndAtivoTrueOrderByDiaVencimentoAscIdAsc(Long usuarioId);
    List<CompromissoRecorrenteEntity> findByUsuarioIdOrderByDiaVencimentoAscIdAsc(Long usuarioId);
    Optional<CompromissoRecorrenteEntity> findByIdAndUsuarioId(Long id, Long usuarioId);
}
