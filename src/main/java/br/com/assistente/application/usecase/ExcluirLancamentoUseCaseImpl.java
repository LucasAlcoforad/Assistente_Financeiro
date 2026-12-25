package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ExcluirLancamentoUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExcluirLancamentoUseCaseImpl implements ExcluirLancamentoUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;

    public ExcluirLancamentoUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                        LancamentoRepositoryPort lancamentoRepository,
                                        CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public void executar(Long idTelegram, Long idLancamento) {
        if (idTelegram == null || idLancamento == null) {
            throw new RegraNegocioException("ID do Telegram e ID do lançamento são obrigatórios.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        Lancamento existente = lancamentoRepository.findById(idLancamento)
                .filter(l -> l.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado: " + idLancamento));

        boolean ehDeHoje = existente.getDataLancamento().toLocalDate().equals(usuario.getDataReferencia());
        usuario.reverterLancamento(existente, ehDeHoje);

        lancamentoRepository.deleteById(existente.getId());
        usuarioRepository.save(usuario);
        cachePort.invalidar(idTelegram);
    }
}
