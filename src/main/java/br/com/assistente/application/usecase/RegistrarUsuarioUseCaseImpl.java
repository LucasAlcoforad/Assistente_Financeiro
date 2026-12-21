package br.com.assistente.application.usecase;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.FusoHorario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class RegistrarUsuarioUseCaseImpl implements RegistrarUsuarioUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CachePort cachePort;

    public RegistrarUsuarioUseCaseImpl(UsuarioRepositoryPort usuarioRepository, CachePort cachePort) {
        this.usuarioRepository = usuarioRepository;
        this.cachePort = cachePort;
    }

    @Override
    @Transactional
    public Usuario executar(RegistrarUsuarioCommand command) {
        if (command == null || command.idTelegram() == null || command.idTelegram() <= 0) {
            throw new RegraNegocioException("ID do Telegram deve ser um número positivo.");
        }
        if (command.nome() == null || command.nome().isBlank()) {
            throw new RegraNegocioException("Nome é obrigatório.");
        }
        String nome = command.nome().trim();
        if (nome.length() > 255) {
            throw new RegraNegocioException("Nome deve ter no máximo 255 caracteres.");
        }

        Optional<Usuario> existente = usuarioRepository.findByIdTelegram(command.idTelegram());

        Usuario usuario;
        if (existente.isPresent()) {
            Usuario u = existente.get();
            BigDecimal saldo = command.saldoTotal() != null ? command.saldoTotal() : u.getSaldoTotal();
            usuario = new Usuario(
                    u.getId(),
                    command.idTelegram(),
                    nome,
                    saldo,
                    u.getDataReferencia(),
                    u.getTotalGastoHoje(),
                    u.getTotalGanhoHoje()
            );
        } else {
            BigDecimal saldo = command.saldoTotal() != null ? command.saldoTotal() : BigDecimal.ZERO;
            usuario = new Usuario(null, command.idTelegram(), nome, saldo, LocalDate.now(FusoHorario.BRASILIA));
        }

        Usuario salvo = usuarioRepository.save(usuario);
        cachePort.invalidar(command.idTelegram());
        return salvo;
    }
}
