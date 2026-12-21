package br.com.assistente.domain;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UsuarioTest {

    @Test
    @DisplayName("Lançamento diário de saída deve subtrair do saldo total e somar ao total gasto hoje")
    void deveProcessarLancamentoDiarioDeSaida() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1000.00"), LocalDate.of(2026, 11, 14));
        Lancamento lancamento = new Lancamento(null, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("50.00"), "Almoço", LocalDateTime.now(), null);

        usuario.adicionarLancamento(lancamento);

        assertThat(usuario.getSaldoTotal()).isEqualTo(new BigDecimal("950.00"));
        assertThat(usuario.getTotalGastoHoje()).isEqualTo(new BigDecimal("50.00"));
        assertThat(usuario.getTotalGanhoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Lançamento diário de entrada deve somar ao saldo total e somar ao total ganho hoje")
    void deveProcessarLancamentoDiarioDeEntrada() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1000.00"), LocalDate.of(2026, 11, 14));
        Lancamento lancamento = new Lancamento(null, 1L, TipoFluxo.ENTRADA, Frequencia.DIARIO,
                new BigDecimal("20.00"), "Reembolso café", LocalDateTime.now(), null);

        usuario.adicionarLancamento(lancamento);

        assertThat(usuario.getSaldoTotal()).isEqualTo(new BigDecimal("1020.00"));
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(usuario.getTotalGanhoHoje()).isEqualTo(new BigDecimal("20.00"));
    }

    @Test
    @DisplayName("Lançamento mensal de saída deve subtrair do saldo total mas não afetar gastos diários de hoje")
    void deveProcessarLancamentoMensalDeSaida() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("2000.00"), LocalDate.of(2026, 11, 14));
        Lancamento lancamento = new Lancamento(null, 1L, TipoFluxo.SAIDA, Frequencia.MENSAL,
                new BigDecimal("500.00"), "Conserto carro", LocalDateTime.now(), null);

        usuario.adicionarLancamento(lancamento);

        assertThat(usuario.getSaldoTotal()).isEqualTo(new BigDecimal("1500.00"));
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Lançamento mensal de entrada deve somar ao saldo total mas não afetar ganhos diários de hoje")
    void deveProcessarLancamentoMensalDeEntrada() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("2000.00"), LocalDate.of(2026, 11, 14));
        Lancamento lancamento = new Lancamento(null, 1L, TipoFluxo.ENTRADA, Frequencia.MENSAL,
                new BigDecimal("3000.00"), "Salário", LocalDateTime.now(), null);

        usuario.adicionarLancamento(lancamento);

        assertThat(usuario.getSaldoTotal()).isEqualTo(new BigDecimal("5000.00"));
        assertThat(usuario.getTotalGanhoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Lazy Rollover: quando virar o dia no mesmo mês, zera totais do dia e atualiza dataReferencia")
    void deveExecutarRolloverDiarioNoMesmoMes() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1000.00"), LocalDate.of(2026, 11, 14));
        usuario.adicionarLancamento(new Lancamento(null, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("60.00"), "Jantar", LocalDateTime.now(), null));

        assertThat(usuario.getTotalGastoHoje()).isEqualTo(new BigDecimal("60.00"));

        LocalDate novoDia = LocalDate.of(2026, 11, 15);
        boolean executou = usuario.processarRollover(novoDia, List.of());

        assertThat(executou).isTrue();
        assertThat(usuario.getDataReferencia()).isEqualTo(novoDia);
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(usuario.getTotalGanhoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Lazy Rollover: não deve executar quando a dataReferencia for igual a hoje")
    void naoDeveExecutarRolloverNoMesmoDia() {
        LocalDate hoje = LocalDate.of(2026, 11, 14);
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1000.00"), hoje);
        usuario.adicionarLancamento(new Lancamento(null, 1L, TipoFluxo.SAIDA, Frequencia.DIARIO,
                new BigDecimal("40.00"), "Almoço", LocalDateTime.now(), null));

        boolean executou = usuario.processarRollover(hoje, List.of());

        assertThat(executou).isFalse();
        assertThat(usuario.getDataReferencia()).isEqualTo(hoje);
        assertThat(usuario.getTotalGastoHoje()).isEqualTo(new BigDecimal("40.00"));
    }

    @Test
    @DisplayName("Lazy Rollover: ao passar pelo dia de vencimento deve descontar do saldo total, gerar lançamento e decrementar parcela")
    void deveLiquidarCompromissosAoPassarPeloDiaDeVencimento() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("3000.00"), LocalDate.of(2027, 1, 5));

        CompromissoRecorrente aluguel = new CompromissoRecorrente(
                1L, 1L, "Aluguel", new BigDecimal("1000.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 10, true, LocalDate.of(2026, 12, 1)
        );
        CompromissoRecorrente geladeira = new CompromissoRecorrente(
                2L, 1L, "Geladeira 4x", new BigDecimal("400.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 4, 10, true, LocalDate.of(2026, 12, 18)
        );
        CompromissoRecorrente ultimaParcela = new CompromissoRecorrente(
                3L, 1L, "Celular 10x", new BigDecimal("200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 10, 1, 10, true, LocalDate.of(2026, 2, 10)
        );
        CompromissoRecorrente futuro = new CompromissoRecorrente(
                4L, 1L, "Internet dia 20", new BigDecimal("120.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 20, true, LocalDate.of(2026, 1, 1)
        );

        List<CompromissoRecorrente> compromissos = new ArrayList<>(List.of(aluguel, geladeira, ultimaParcela, futuro));

        // Avanca de 05/01 para 10/01 -> liquida os 3 do dia 10, mas NAO o do dia 20
        List<Lancamento> liquidacoes = usuario.processarRolloverComLiquidacoes(LocalDate.of(2027, 1, 10), compromissos);

        assertThat(liquidacoes).hasSize(3);
        // 3000 - 1000 - 400 - 200 = 1400.00
        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("1400.00");
        assertThat(usuario.getTotalGastoHoje()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(aluguel.isAtivo()).isTrue();
        assertThat(geladeira.getParcelasRestantes()).isEqualTo(3);
        assertThat(geladeira.isAtivo()).isTrue();
        assertThat(ultimaParcela.getParcelasRestantes()).isEqualTo(0);
        assertThat(ultimaParcela.isAtivo()).isFalse();
        assertThat(futuro.isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Lazy Rollover: salto de múltiplos meses liquida todas as datas de vencimento atravessadas e respeita limite de parcelas")
    void deveExecutarRolloverMultiplosMesesELiquidarCadaVencimento() {
        LocalDate dataOutubro = LocalDate.of(2026, 10, 15);
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("3000.00"), dataOutubro);

        CompromissoRecorrente sofa5x = new CompromissoRecorrente(
                1L, 1L, "Sofá 5x", new BigDecimal("200.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 5, 5, 10, true, dataOutubro
        );
        CompromissoRecorrente tv2x = new CompromissoRecorrente(
                2L, 1L, "TV 2x", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 2, 2, 10, true, dataOutubro
        );

        // Acessa em 15/01/2027 -> atravessa 10/11, 10/12 e 10/01 (3 vencimentos)
        LocalDate dataJaneiro = LocalDate.of(2027, 1, 15);
        List<Lancamento> liquidacoes = usuario.processarRolloverComLiquidacoes(dataJaneiro, List.of(sofa5x, tv2x));

        // Sofá 5x: 3 parcelas liquidadas (600.00) -> restam 2
        // TV 2x: 2 parcelas liquidadas (200.00) -> resta 0 (desativada, nao cobra a 3a!)
        assertThat(liquidacoes).hasSize(5);
        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("2200.00");
        assertThat(sofa5x.getParcelasRestantes()).isEqualTo(2);
        assertThat(sofa5x.isAtivo()).isTrue();
        assertThat(tv2x.getParcelasRestantes()).isEqualTo(0);
        assertThat(tv2x.isAtivo()).isFalse();
    }

    @Test
    @DisplayName("Lazy Rollover: vencimento dia 31 ajusta para último dia de fevereiro e entrada recorrente soma ao saldo")
    void deveAjustarVencimentoEmMesCurtoECreditarEntradaRecorrente() {
        Usuario usuario = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1000.00"), LocalDate.of(2027, 2, 1));

        CompromissoRecorrente salario = new CompromissoRecorrente(
                1L, 1L, "Salário", new BigDecimal("5000.00"),
                TipoFluxo.ENTRADA, TipoRecorrencia.INDEFINIDO, null, null, 5, true, LocalDate.of(2026, 1, 1)
        );
        CompromissoRecorrente contaDia31 = new CompromissoRecorrente(
                2L, 1L, "Conta Fim do Mês", new BigDecimal("300.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 31, true, LocalDate.of(2026, 1, 1)
        );

        // Fevereiro de 2027 tem 28 dias -> dia 31 liquida em 28/02/2027
        List<Lancamento> liquidacoes = usuario.processarRolloverComLiquidacoes(
                LocalDate.of(2027, 2, 28), List.of(salario, contaDia31)
        );

        assertThat(liquidacoes).hasSize(2);
        // 1000 + 5000 - 300 = 5700.00
        assertThat(usuario.getSaldoTotal()).isEqualByComparingTo("5700.00");
    }
}
