package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.CompromissoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AtualizarCompromissoRecorrenteUseCaseImpl implements AtualizarCompromissoRecorrenteUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final CachePort cachePort;

    public AtualizarCompromissoRecorrenteUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
                                                     CompromissoRepositoryPort compromissoRepository,
                                                     CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.compromissoRepository = compromissoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public CompromissoRecorrente executar(AtualizarCompromissoCommand command) {
        if (command == null) {
            throw new RegraNegocioException("Comando de atualização não pode ser nulo.");
        }
        if (command.idTelegram() == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
        }
        if (command.compromissoId() == null || command.compromissoId() <= 0) {
            throw new RegraNegocioException("ID do compromisso inválido.");
        }
        if (command.descricao() == null && command.valor() == null
                && command.diaVencimento() == null && command.parcelasRestantes() == null) {
            throw new RegraNegocioException("Informe ao menos um campo para atualizar.");
        }

        String descricaoLimpa = null;
        if (command.descricao() != null) {
            descricaoLimpa = command.descricao().trim();
            if (descricaoLimpa.isEmpty()) {
                throw new RegraNegocioException("Descrição do compromisso não pode ser vazia.");
            }
            if (descricaoLimpa.length() > 255) {
                throw new RegraNegocioException("Descrição do compromisso deve ter no máximo 255 caracteres.");
            }
        }
        if (command.valor() != null && command.valor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("O valor do compromisso deve ser maior que zero.");
        }
        if (command.diaVencimento() != null && (command.diaVencimento() < 1 || command.diaVencimento() > 31)) {
            throw new RegraNegocioException("Dia de vencimento deve estar entre 1 e 31.");
        }
        if (command.parcelasRestantes() != null && command.parcelasRestantes() <= 0) {
            throw new RegraNegocioException("Parcelas restantes deve ser maior que zero.");
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        CompromissoRecorrente compromisso = compromissoRepository
                .findByIdAndUsuarioId(command.compromissoId(), usuario.getId())
                .orElseThrow(() -> new CompromissoNaoEncontradoException(command.compromissoId()));

        if (!compromisso.isAtivo()) {
            throw new RegraNegocioException("Não é possível editar um compromisso desativado.");
        }
        if (command.parcelasRestantes() != null && compromisso.getTipoRecorrencia() != TipoRecorrencia.PARCELADO) {
            throw new RegraNegocioException("Somente compromissos parcelados possuem parcelas restantes.");
        }

        compromisso.atualizar(descricaoLimpa, command.valor(), command.diaVencimento(), command.parcelasRestantes());
        CompromissoRecorrente salvo = compromissoRepository.save(compromisso);
        cachePort.invalidar(command.idTelegram());
        return salvo;
    }
}
