package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.CompromissoNaoEncontradoException;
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
    public CompromissoRecorrente executar(Long idTelegram, Long compromissoId) {
        if (idTelegram == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
        }
        if (compromissoId == null || compromissoId <= 0) {
            throw new RegraNegocioException("ID do compromisso inválido.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        CompromissoRecorrente compromisso = compromissoRepository.findByIdAndUsuarioId(compromissoId, usuario.getId())
                .orElseThrow(() -> new CompromissoNaoEncontradoException(compromissoId));

        if (!compromisso.isAtivo()) {
            throw new RegraNegocioException("Este compromisso já está desativado.");
        }

        compromisso.desativar();
        CompromissoRecorrente salvo = compromissoRepository.save(compromisso);
        cachePort.invalidar(idTelegram);
        return salvo;
    }
}
