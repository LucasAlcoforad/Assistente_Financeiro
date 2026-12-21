package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.FusoHorario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ProcessarLazyRolloverUseCaseImpl implements ProcessarLazyRolloverUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;

    public ProcessarLazyRolloverUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                            CompromissoRepositoryPort compromissoRepository,
                                            LancamentoRepositoryPort lancamentoRepository,
                                            CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.compromissoRepository = compromissoRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public Usuario executar(Long idTelegram, LocalDate dataAtual) {
        LocalDate hoje = dataAtual != null ? dataAtual : LocalDate.now(FusoHorario.BRASILIA);

        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        if (!hoje.isAfter(usuario.getDataReferencia())) {
            return usuario;
        }

        List<CompromissoRecorrente> compromissos = compromissoRepository.listarAtivosPorUsuario(usuario.getId());
        List<Lancamento> liquidacoes = usuario.processarRolloverComLiquidacoes(hoje, compromissos);

        for (Lancamento lancamento : liquidacoes) {
            lancamentoRepository.save(lancamento);
        }
        if (compromissos != null) {
            for (CompromissoRecorrente compromisso : compromissos) {
                compromissoRepository.save(compromisso);
            }
        }
        usuario = usuarioRepository.save(usuario);
        cachePort.invalidar(idTelegram);

        return usuario;
    }
}
