package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class AjustarSaldoUsuarioUseCaseImpl implements AjustarSaldoUsuarioUseCase {

    public static final String CATEGORIA_AJUSTE = "Ajuste de Saldo";
    private static final String DESCRICAO_PADRAO = "Ajuste manual de saldo";

    private final ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;
    private final UsuarioRepositoryPort usuarioRepository;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final CachePort cachePort;

    public AjustarSaldoUsuarioUseCaseImpl(ProcessarLazyRolloverUseCase processarLazyRolloverUseCase,
                                          UsuarioRepositoryPort usuarioRepository,
                                          LancamentoRepositoryPort lancamentoRepository,
                                          CachePort cachePort) {
        this.processarLazyRolloverUseCase = processarLazyRolloverUseCase;
        this.usuarioRepository = usuarioRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public ResultadoAjusteSaldo executar(AjustarSaldoCommand command) {
        if (command == null || command.idTelegram() == null || command.idTelegram() <= 0) {
            throw new RegraNegocioException("ID do Telegram deve ser um número positivo.");
        }
        if (command.novoSaldoTotal() == null) {
            throw new RegraNegocioException("Novo saldo total é obrigatório.");
        }
        if (command.motivo() != null && command.motivo().trim().length() > 255) {
            throw new RegraNegocioException("Motivo do ajuste deve ter no máximo 255 caracteres.");
        }

        LocalDate hoje = command.dataAtual() != null ? command.dataAtual() : LocalDate.now(FusoHorario.BRASILIA);
        Usuario usuario = processarLazyRolloverUseCase.executar(command.idTelegram(), hoje);

        BigDecimal novoSaldo = command.novoSaldoTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferenca = novoSaldo.subtract(usuario.getSaldoTotal()).setScale(2, RoundingMode.HALF_UP);

        if (diferenca.compareTo(BigDecimal.ZERO) == 0) {
            return new ResultadoAjusteSaldo(usuario, null);
        }

        TipoFluxo tipoFluxo = diferenca.compareTo(BigDecimal.ZERO) > 0 ? TipoFluxo.ENTRADA : TipoFluxo.SAIDA;
        String descricao = (command.motivo() != null && !command.motivo().isBlank())
                ? command.motivo().trim()
                : DESCRICAO_PADRAO;
        LocalDateTime dataLancamento = command.dataAtual() != null
                ? LocalDateTime.of(hoje, LocalTime.now(FusoHorario.BRASILIA))
                : LocalDateTime.now(FusoHorario.BRASILIA);

        Lancamento lancamentoAjuste = new Lancamento(
                null,
                usuario.getId(),
                tipoFluxo,
                Frequencia.MENSAL,
                diferenca.abs(),
                descricao,
                CATEGORIA_AJUSTE,
                dataLancamento,
                null
        );

        usuario.adicionarLancamento(lancamentoAjuste);
        Lancamento lancamentoSalvo = lancamentoRepository.save(lancamentoAjuste);
        Usuario usuarioSalvo = usuarioRepository.save(usuario);
        cachePort.invalidar(command.idTelegram());

        return new ResultadoAjusteSaldo(usuarioSalvo, lancamentoSalvo);
    }
}
