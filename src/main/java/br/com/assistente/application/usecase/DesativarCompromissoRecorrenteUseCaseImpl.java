package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.DesativarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DesativarCompromissoRecorrenteUseCaseImpl implements DesativarCompromissoRecorrenteUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final CachePort cachePort;

    public DesativarCompromissoRecorrenteUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                                    CompromissoRepositoryPort compromissoRepository,
                                                    CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.compromissoRepository = compromissoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public void executar(Long idTelegram, Long idCompromisso) {
        if (idTelegram == null || idCompromisso == null) {
            throw new RegraNegocioException("ID do Telegram e ID do compromisso são obrigatórios.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        CompromissoRecorrente existente = compromissoRepository.findById(idCompromisso)
                .filter(c -> c.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compromisso não encontrado: " + idCompromisso));

        existente.desativar();
        compromissoRepository.save(existente);
        cachePort.invalidar(idTelegram);
    }
}
