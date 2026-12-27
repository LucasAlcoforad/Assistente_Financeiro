package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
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
        if (command == null || command.idTelegram() == null || command.idCompromisso() == null) {
            throw new RegraNegocioException("ID do Telegram e ID do compromisso são obrigatórios.");
        }
        if (command.descricao() == null || command.descricao().isBlank()) {
            throw new RegraNegocioException("Descrição do compromisso é obrigatória.");
        }
        if (command.descricao().trim().length() > 255) {
            throw new RegraNegocioException("Descrição do compromisso deve ter no máximo 255 caracteres.");
        }
        if (command.categoria() != null && command.categoria().trim().length() > 100) {
            throw new RegraNegocioException("Categoria do compromisso deve ter no máximo 100 caracteres.");
        }
        if (command.valor() == null || command.valor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("O valor do compromisso deve ser maior que zero.");
        }
        if (command.tipoFluxo() == null) {
            throw new RegraNegocioException("O tipo de fluxo é obrigatório.");
        }
        if (command.tipoRecorrencia() == null) {
            throw new RegraNegocioException("O tipo de recorrência é obrigatório.");
        }
        if (command.diaVencimento() != null && (command.diaVencimento() < 1 || command.diaVencimento() > 31)) {
            throw new RegraNegocioException("Dia de vencimento deve estar entre 1 e 31.");
        }
        if (command.tipoRecorrencia() == TipoRecorrencia.PARCELADO
                && (command.parcelasTotais() == null || command.parcelasTotais() <= 0)) {
            throw new RegraNegocioException("Compromisso parcelado deve conter um número de parcelas maior que zero.");
        }
        if (command.tipoRecorrencia() == TipoRecorrencia.INDEFINIDO
                && (command.parcelasTotais() != null || command.parcelasRestantes() != null)) {
            throw new RegraNegocioException(
                    "Compromisso com recorrência INDEFINIDO não deve informar parcelas. Para compras parceladas, utilize tipoRecorrencia = PARCELADO."
            );
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        CompromissoRecorrente existente = compromissoRepository.findById(command.idCompromisso())
                .filter(c -> c.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compromisso não encontrado: " + command.idCompromisso()));

        Integer parcelasRestantes = null;
        if (command.tipoRecorrencia() == TipoRecorrencia.PARCELADO) {
            if (command.parcelasRestantes() != null) {
                if (command.parcelasRestantes() < 0 || command.parcelasRestantes() > command.parcelasTotais()) {
                    throw new RegraNegocioException(
                            "Parcelas restantes deve estar entre 0 e o total de parcelas (" + command.parcelasTotais() + ")."
                    );
                }
                parcelasRestantes = command.parcelasRestantes();
            } else if (existente.getTipoRecorrencia() == TipoRecorrencia.PARCELADO
                    && existente.getParcelasTotais() != null
                    && existente.getParcelasRestantes() != null) {
                int delta = command.parcelasTotais() - existente.getParcelasTotais();
                parcelasRestantes = Math.max(0, Math.min(command.parcelasTotais(), existente.getParcelasRestantes() + delta));
            } else {
                parcelasRestantes = command.parcelasTotais();
            }
        }

        boolean ativo = (parcelasRestantes != null && parcelasRestantes == 0) ? false : existente.isAtivo();

        CompromissoRecorrente atualizado = new CompromissoRecorrente(
                existente.getId(),
                usuario.getId(),
                command.descricao().trim(),
                command.categoria(),
                command.valor(),
                command.tipoFluxo(),
                command.tipoRecorrencia(),
                command.tipoRecorrencia() == TipoRecorrencia.PARCELADO ? command.parcelasTotais() : null,
                parcelasRestantes,
                command.diaVencimento(),
                ativo,
                existente.getDataInicio()
        );

        CompromissoRecorrente salvo = compromissoRepository.save(atualizado);
        cachePort.invalidar(command.idTelegram());
        return salvo;
    }
}
