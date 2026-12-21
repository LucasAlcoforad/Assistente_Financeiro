package br.com.assistente.infrastructure.persistence;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class PersistenceAdaptersIntegrationTest {

    @Autowired
    private UsuarioRepositoryPort usuarioRepository;

    @Autowired
    private LancamentoRepositoryPort lancamentoRepository;

    @Autowired
    private CompromissoRepositoryPort compromissoRepository;

    @Test
    void deveSalvarBuscarEAtualizarUsuarioNoBanco() {
        Usuario criado = usuarioRepository.save(
                new Usuario(null, 55001L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2026, 11, 14))
        );
        assertThat(criado.getId()).isNotNull();

        Optional<Usuario> encontrado = usuarioRepository.findByIdTelegram(55001L);
        assertThat(encontrado).isPresent();
        assertThat(encontrado.get().getSaldoTotal()).isEqualByComparingTo("3000.00");

        Usuario atualizado = usuarioRepository.save(
                new Usuario(criado.getId(), 55001L, "Lucas Silva", new BigDecimal("2800.00"), LocalDate.of(2026, 11, 14))
        );
        assertThat(atualizado.getNome()).isEqualTo("Lucas Silva");
        assertThat(atualizado.getSaldoTotal()).isEqualByComparingTo("2800.00");
    }

    @Test
    void deveSalvarEListarLancamentosApenasDaDataSolicitada() {
        Usuario usuario = usuarioRepository.save(
                new Usuario(null, 55002L, "Ana", new BigDecimal("1000.00"), LocalDate.of(2026, 11, 14))
        );

        LocalDate hoje = LocalDate.of(2026, 11, 14);
        lancamentoRepository.save(new Lancamento(
                null, usuario.getId(), TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("35.50"), "Almoço", LocalDateTime.of(2026, 11, 14, 12, 30), null
        ));
        lancamentoRepository.save(new Lancamento(
                null, usuario.getId(), TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("20.00"), "Ontem", LocalDateTime.of(2026, 11, 13, 18, 0), null
        ));

        List<Lancamento> hojeLista = lancamentoRepository.listarPorUsuarioEData(usuario.getId(), hoje);
        assertThat(hojeLista).hasSize(1);
        assertThat(hojeLista.getFirst().getDescricao()).isEqualTo("Almoço");
    }

    @Test
    void deveSalvarEListarApenasCompromissosAtivos() {
        Usuario usuario = usuarioRepository.save(
                new Usuario(null, 55003L, "Carlos", new BigDecimal("4000.00"), LocalDate.of(2026, 11, 14))
        );

        compromissoRepository.save(new CompromissoRecorrente(
                null, usuario.getId(), "Aluguel", new BigDecimal("1200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 5, true, LocalDate.of(2026, 11, 1)
        ));
        compromissoRepository.save(new CompromissoRecorrente(
                null, usuario.getId(), "Quitado", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 2, 0, 10, false, LocalDate.of(2026, 9, 1)
        ));

        List<CompromissoRecorrente> ativos = compromissoRepository.listarAtivosPorUsuario(usuario.getId());
        assertThat(ativos).hasSize(1);
        assertThat(ativos.getFirst().getDescricao()).isEqualTo("Aluguel");
    }
}
