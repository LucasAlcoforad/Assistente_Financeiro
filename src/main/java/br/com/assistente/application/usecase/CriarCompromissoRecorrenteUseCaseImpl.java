package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Service
public class CriarCompromissoRecorrenteUseCaseImpl implements CriarCompromissoRecorrenteUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CompromissoRepositoryPort compromissoRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;

    public CriarCompromissoRecorrenteUseCaseImpl(UsuarioRepositoryPort usuarioRepository,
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
    public CompromissoRecorrente executar(CriarCompromissoCommand command) {
        if (command == null) {
            throw new RegraNegocioException("Comando de criação de compromisso não pode ser nulo.");
        }
        if (command.idTelegram() == null) {
            throw new RegraNegocioException("ID do Telegram é obrigatório.");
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
        if (command.tipoRecorrencia() == TipoRecorrencia.PARCELADO) {
            if (command.parcelasTotais() == null || command.parcelasTotais() <= 0) {
                throw new RegraNegocioException("Compromisso parcelado deve conter um número de parcelas maior que zero.");
            }
        } else if (command.tipoRecorrencia() == TipoRecorrencia.INDEFINIDO && command.parcelasTotais() != null) {
            throw new RegraNegocioException(
                    "Compromisso com recorrência INDEFINIDO não deve informar parcelas. Para compras parceladas, utilize tipoRecorrencia = PARCELADO."
            );
        }

        Usuario usuario = usuarioRepository.findByIdTelegram(command.idTelegram())
                .orElseThrow(() -> new UsuarioNaoEncontradoException(command.idTelegram()));

        Integer parcelasRestantes = command.tipoRecorrencia() == TipoRecorrencia.PARCELADO ? command.parcelasTotais() : null;
        LocalDate dataInicio = command.dataInicio() != null ? command.dataInicio() : LocalDate.now(FusoHorario.BRASILIA);

        CompromissoRecorrente compromisso = new CompromissoRecorrente(
                null,
                usuario.getId(),
                command.descricao().trim(),
                command.categoria(),
                command.valor(),
                command.tipoFluxo(),
                command.tipoRecorrencia(),
                command.parcelasTotais(),
                parcelasRestantes,
                command.diaVencimento(),
                true,
                dataInicio
        );

        CompromissoRecorrente salvo = compromissoRepository.save(compromisso);

        // Se o vencimento cai exatamente hoje no momento do cadastro, já liquida a competência de hoje
        if (dataInicio.equals(salvo.vencimentoNoMes(YearMonth.from(dataInicio)))) {
            Lancamento lancamento = new Lancamento(
                    null,
                    usuario.getId(),
                    salvo.getTipoFluxo(),
                    Frequencia.MENSAL,
                    salvo.getValor(),
                    salvo.getDescricao(),
                    salvo.getCategoria(),
                    dataInicio.atStartOfDay(),
                    salvo.getId()
            );
            usuario.adicionarLancamento(lancamento);
            salvo.decrementarParcela();
            lancamentoRepository.save(lancamento);
            usuarioRepository.save(usuario);
            salvo = compromissoRepository.save(salvo);
        }

        cachePort.invalidar(command.idTelegram());

        return salvo;
    }
}
