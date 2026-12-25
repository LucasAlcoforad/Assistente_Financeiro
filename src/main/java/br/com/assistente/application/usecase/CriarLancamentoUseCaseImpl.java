package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.FusoHorario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class CriarLancamentoUseCaseImpl implements CriarLancamentoUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;
    private final ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;

    public CriarLancamentoUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                     LancamentoRepositoryPort lancamentoRepository,
                                     CachePort cachePort,
                                     ProcessarLazyRolloverUseCase processarLazyRolloverUseCase) {
        this.usuarioRepository = usuarioRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.cachePort = cachePort;
        this.processarLazyRolloverUseCase = processarLazyRolloverUseCase;
    }

    @Override
    @Transactional
    public Lancamento executar(CriarLancamentoCommand command) {
        if (command == null) {
            throw new RegraNegocioException("Comando de criação de lançamento não pode ser nulo.");
        }
        if (command.idTelegram() == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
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

        LocalDate hoje = command.dataAtual() != null ? command.dataAtual() : LocalDate.now(FusoHorario.BRASILIA);

        Usuario usuario = processarLazyRolloverUseCase.executar(command.idTelegram(), hoje);

        Lancamento lancamento = new Lancamento(
                null,
                usuario.getId(),
                command.tipoFluxo(),
                command.frequencia(),
                command.valor(),
                command.descricao(),
                command.categoria(),
                hoje.atTime(LocalTime.now(FusoHorario.BRASILIA)),
                command.idCompromissoOrigem()
        );

        usuario.adicionarLancamento(lancamento);

        Lancamento salvo = lancamentoRepository.save(lancamento);
        usuarioRepository.save(usuario);

        cachePort.invalidar(command.idTelegram());

        return salvo;
    }
}
