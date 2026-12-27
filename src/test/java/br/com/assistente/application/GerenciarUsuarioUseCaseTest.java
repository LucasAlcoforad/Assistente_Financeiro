package br.com.assistente.application;

import br.com.assistente.application.usecase.AjustarSaldoUsuarioUseCaseImpl;
import br.com.assistente.application.usecase.AtualizarPerfilUsuarioUseCaseImpl;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.AjustarSaldoCommand;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.ResultadoAjusteSaldo;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase.AtualizarPerfilCommand;
import br.com.assistente.domain.ports.in.ProcessarLazyRolloverUseCase;
import br.com.assistente.domain.ports.out.CachePort;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.service.NormalizadorTexto;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GerenciarUsuarioUseCaseTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private LancamentoRepositoryPort lancamentoRepository;
    @Mock
    private ProcessarLazyRolloverUseCase processarLazyRolloverUseCase;
    @Mock
    private CachePort cachePort;

    private AtualizarPerfilUsuarioUseCaseImpl atualizarPerfilUseCase;
    private AjustarSaldoUsuarioUseCaseImpl ajustarSaldoUseCase;

    @BeforeEach
    void setUp() {
        atualizarPerfilUseCase = new AtualizarPerfilUsuarioUseCaseImpl(usuarioRepository, cachePort);
        ajustarSaldoUseCase = new AjustarSaldoUsuarioUseCaseImpl(
                processarLazyRolloverUseCase, usuarioRepository, lancamentoRepository, cachePort
        );
    }

    @Test
    @DisplayName("PATCH perfil atualiza nome preservando saldoTotal e contadores diários")
    void deveAtualizarNomePreservandoSaldoEContadores() {
        Usuario existente = new Usuario(
                5L, 200L, "Antigo", new BigDecimal("1800.00"),
                LocalDate.of(2026, 12, 27), new BigDecimal("40.00"), new BigDecimal("10.00")
        );
        when(usuarioRepository.findByIdTelegram(200L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario salvo = atualizarPerfilUseCase.executar(new AtualizarPerfilCommand(200L, "Novo Nome"));

        assertThat(salvo.getNome()).isEqualTo("Novo Nome");
        assertThat(salvo.getSaldoTotal()).isEqualByComparingTo("1800.00");
        assertThat(salvo.getTotalGastoHoje()).isEqualByComparingTo("40.00");
        assertThat(salvo.getTotalGanhoHoje()).isEqualByComparingTo("10.00");
        verify(cachePort).invalidar(200L);
    }

    @Test
    @DisplayName("Ajuste de saldo para maior gera lançamento MENSAL ENTRADA na categoria 'Ajuste de Saldo'")
    void deveAjustarSaldoParaMaiorGerandoLancamentoEntrada() {
        LocalDate hoje = LocalDate.of(2026, 12, 27);
        Usuario usuario = new Usuario(5L, 200L, "Lucas", new BigDecimal("3610.00"), hoje);

        when(processarLazyRolloverUseCase.executar(200L, hoje)).thenReturn(usuario);
        when(lancamentoRepository.save(any(Lancamento.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        ResultadoAjusteSaldo res = ajustarSaldoUseCase.executar(
                new AjustarSaldoCommand(200L, new BigDecimal("5000.00"), "Conciliação bancária", hoje)
        );

        assertThat(res.usuario().getSaldoTotal()).isEqualByComparingTo("5000.00");
        assertThat(res.lancamentoAjuste()).isNotNull();
        assertThat(res.lancamentoAjuste().getTipoFluxo()).isEqualTo(TipoFluxo.ENTRADA);
        assertThat(res.lancamentoAjuste().getFrequencia()).isEqualTo(Frequencia.MENSAL);
        assertThat(res.lancamentoAjuste().getValor()).isEqualByComparingTo("1390.00");
        assertThat(res.lancamentoAjuste().getCategoria()).isEqualTo("Ajuste de Saldo");
        assertThat(res.lancamentoAjuste().getDescricao()).isEqualTo("Conciliação bancária");
        verify(cachePort).invalidar(200L);
    }

    @Test
    @DisplayName("Ajuste de saldo para menor gera lançamento MENSAL SAIDA e ajuste igual não gera lançamento")
    void deveAjustarSaldoParaMenorOuIgnorarSemDiferenca() {
        LocalDate hoje = LocalDate.of(2026, 12, 27);
        Usuario usuario = new Usuario(5L, 200L, "Lucas", new BigDecimal("1000.00"), hoje);

        when(processarLazyRolloverUseCase.executar(200L, hoje)).thenReturn(usuario);
        when(lancamentoRepository.save(any(Lancamento.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        ResultadoAjusteSaldo resSaida = ajustarSaldoUseCase.executar(
                new AjustarSaldoCommand(200L, new BigDecimal("850.00"), null, hoje)
        );
        assertThat(resSaida.usuario().getSaldoTotal()).isEqualByComparingTo("850.00");
        assertThat(resSaida.lancamentoAjuste().getTipoFluxo()).isEqualTo(TipoFluxo.SAIDA);
        assertThat(resSaida.lancamentoAjuste().getValor()).isEqualByComparingTo("150.00");
        assertThat(resSaida.lancamentoAjuste().getDescricao()).isEqualTo("Ajuste manual de saldo");

        ResultadoAjusteSaldo resZero = ajustarSaldoUseCase.executar(
                new AjustarSaldoCommand(200L, new BigDecimal("850.00"), "Mesmo valor", hoje)
        );
        assertThat(resZero.lancamentoAjuste()).isNull();
    }

    @Test
    @DisplayName("NormalizadorTexto unifica acentos, maiúsculas e espaços")
    void deveNormalizarAcentosECase() {
        assertThat(NormalizadorTexto.normalizar("Alimentação"))
                .isEqualTo(NormalizadorTexto.normalizar("  alimentacao "));
        assertThat(NormalizadorTexto.normalizar("Saúde"))
                .isEqualTo(NormalizadorTexto.normalizar("SAUDE"));
    }
}
