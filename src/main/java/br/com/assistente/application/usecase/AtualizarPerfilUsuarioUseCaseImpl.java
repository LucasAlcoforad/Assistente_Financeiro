package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtualizarPerfilUsuarioUseCaseImpl implements AtualizarPerfilUsuarioUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CachePort cachePort;

    public AtualizarPerfilUsuarioUseCaseImpl(UsuarioRepositoryPort usuarioRepository, CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public Usuario executar(AtualizarPerfilCommand command) {
        if (command == null || command.idTelegram() == null || command.idTelegram() <= 0) {
            throw new RegraNegocioException("ID do Telegram deve ser um número positivo.");
        }
        if (command.nome() == null || command.nome().isBlank()) {
            throw new RegraNegocioException("Nome é obrigatório.");
        }
        String nome = command.nome().trim();
        if (nome.length() > 255) {
            throw new RegraNegocioException("Nome deve ter no máximo 255 caracteres.");
        }

        Usuario existente = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        Usuario atualizado = new Usuario(
                existente.getId(),
                existente.getIdTelegram(),
                nome,
                existente.getSaldoTotal(),
                existente.getDataReferencia(),
                existente.getTotalGastoHoje(),
                existente.getTotalGanhoHoje()
        );

        Usuario salvo = usuarioRepository.save(atualizado);
        cachePort.invalidar(command.idTelegram());
        return salvo;
    }
}
