package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarLancamentoUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AtualizarLancamentoUseCaseImpl implements AtualizarLancamentoUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;

    public AtualizarLancamentoUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                          LancamentoRepositoryPort lancamentoRepository,
                                          CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public Lancamento executar(AtualizarLancamentoCommand command) {
        if (command == null || command.idTelegram() == null || command.idLancamento() == null) {
            throw new RegraNegocioException("ID do Telegram e ID do lançamento são obrigatórios.");
        }
        if (command.valor() == null || command.valor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("O valor do lançamento deve ser maior que zero.");
        }
        if (command.tipoFluxo() == null) {
            throw new RegraNegocioException("O tipo de fluxo (ENTRADA ou SAIDA) é obrigatório.");
        }
        if (command.frequencia() == null) {
            throw new RegraNegocioException("A frequência (DIARIO ou MENSAL) é obrigatória.");
        }
        if (command.descricao() != null && command.descricao().length() > 255) {
            throw new RegraNegocioException("Descrição deve ter no máximo 255 caracteres.");
        }
        if (command.categoria() != null && command.categoria().trim().length() > 100) {
            throw new RegraNegocioException("Categoria deve ter no máximo 100 caracteres.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        Lancamento existente = lancamentoRepository.findById(command.idLancamento())
                .filter(l -> l.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado: " + command.idLancamento()));

        boolean ehDeHoje = existente.getDataLancamento().toLocalDate().equals(usuario.getDataReferencia());

        // Reverte o impacto anterior e aplica o novo valor/tipo
        usuario.reverterLancamento(existente, ehDeHoje);

        Lancamento atualizado = new Lancamento(
                existente.getId(),
                usuario.getId(),
                command.tipoFluxo(),
                command.frequencia(),
                command.valor(),
                command.descricao(),
                command.categoria(),
                existente.getDataLancamento(),
                existente.getIdCompromissoOrigem()
        );

        if (ehDeHoje) {
            usuario.adicionarLancamento(atualizado);
        } else {
            // Para lançamentos de dias anteriores, ajusta apenas o saldoTotal sem mexer nos acumuladores de hoje
            usuario.adicionarLancamento(new Lancamento(
                    atualizado.getId(), usuario.getId(), atualizado.getTipoFluxo(),
                    br.com.assistente.domain.vo.Frequencia.MENSAL,
                    atualizado.getValor(), atualizado.getDescricao(), atualizado.getCategoria(),
                    atualizado.getDataLancamento(), atualizado.getIdCompromissoOrigem()
            ));
        }

        Lancamento salvo = lancamentoRepository.save(atualizado);
        usuarioRepository.save(usuario);
        cachePort.invalidar(command.idTelegram());
        return salvo;
    }
}
