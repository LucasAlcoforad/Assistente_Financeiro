package br.com.assistente.domain;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.service.CalculadoraFinanceira;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalculadoraFinanceiraTest {

    private final CalculadoraFinanceira calculadora = new CalculadoraFinanceira();

    @Test
    @DisplayName("Deve calcular dias restantes corretamente no meio do mês")
    void deveCalcularDiasRestantesNoMeioDoMes() {
        // Mês de novembro tem 30 dias. No dia 14: 30 - 14 + 1 = 17 dias restantes incluindo hoje.
        LocalDate data = LocalDate.of(2026, 11, 14);
        int dias = calculadora.calcularDiasRestantesNoMes(data);
        assertThat(dias).isEqualTo(17);
    }

    @Test
    @DisplayName("Deve calcular 1 dia restante no último dia do mês")
    void deveCalcularUmDiaNoUltimoDiaDoMes() {
        LocalDate data = LocalDate.of(2026, 11, 30);
        int dias = calculadora.calcularDiasRestantesNoMes(data);
        assertThat(dias).isEqualTo(1);
    }

    @Test
    @DisplayName("Deve calcular dias restantes em ano bissexto para fevereiro")
    void deveCalcularDiasRestantesFevereiroBissexto() {
        LocalDate data = LocalDate.of(2024, 2, 1);
        int dias = calculadora.calcularDiasRestantesNoMes(data);
        assertThat(dias).isEqualTo(29);
    }

    @Test
    @DisplayName("Deve calcular cota diária base dividindo saldo livre por dias restantes com 2 casas decimais")
    void deveCalcularCotaDiariaBase() {
        BigDecimal saldoLivre = new BigDecimal("1800.00");
        int diasRestantes = 17;

        BigDecimal cota = calculadora.calcularCotaDiariaBase(saldoLivre, diasRestantes);

        // 1800 / 17 = 105.88235... -> arredondado para 105.88
        assertThat(cota).isEqualTo(new BigDecimal("105.88"));
    }

    @Test
    @DisplayName("Deve lançar exceção se dias restantes for menor ou igual a zero")
    void deveLancarExcecaoParaDiasInvalidos() {
        assertThatThrownBy(() -> calculadora.calcularCotaDiariaBase(BigDecimal.TEN, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Dias restantes deve ser maior que zero");
    }

    @Test
    @DisplayName("Deve calcular saldo diário restante de hoje descontando gastos e somando ganhos à cota")
    void deveCalcularSaldoDiarioRestanteHoje() {
        BigDecimal cota = new BigDecimal("105.88");
        BigDecimal gastosHoje = new BigDecimal("30.00");
        BigDecimal ganhosHoje = BigDecimal.ZERO;

        BigDecimal saldoRestante = calculadora.calcularSaldoDiarioRestanteHoje(cota, gastosHoje, ganhosHoje);

        // 105.88 - 30.00 + 0 = 75.88
        assertThat(saldoRestante).isEqualTo(new BigDecimal("75.88"));
    }

    @Test
    @DisplayName("Deve permitir saldo diário restante negativo quando gastos excedem a cota")
    void deveCalcularSaldoDiarioNegativoQuandoGastosExcedemCota() {
        BigDecimal cota = new BigDecimal("50.00");
        BigDecimal gastosHoje = new BigDecimal("80.00");
        BigDecimal ganhosHoje = new BigDecimal("10.00");

        BigDecimal saldoRestante = calculadora.calcularSaldoDiarioRestanteHoje(cota, gastosHoje, ganhosHoje);

        // 50.00 - 80.00 + 10.00 = -20.00
        assertThat(saldoRestante).isEqualTo(new BigDecimal("-20.00"));
    }

    @Test
    @DisplayName("Deve calcular saldo livre provisionando compromissos pendentes ativos")
    void deveCalcularSaldoLivreComProvisaoDeCompromissos() {
        BigDecimal saldoTotal = new BigDecimal("2500.00");

        CompromissoRecorrente aluguel = new CompromissoRecorrente(
                1L, 100L, "Aluguel", new BigDecimal("700.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 10, true, LocalDate.of(2026, 1, 1)
        );

        CompromissoRecorrente parcelaGeladeira = new CompromissoRecorrente(
                2L, 100L, "Geladeira 4x", new BigDecimal("150.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 4, 3, 20, true, LocalDate.of(2026, 9, 20)
        );

        CompromissoRecorrente inativo = new CompromissoRecorrente(
                3L, 100L, "Academia cancelada", new BigDecimal("100.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 5, false, LocalDate.of(2026, 1, 1)
        );

        BigDecimal saldoLivre = calculadora.calcularSaldoLivre(saldoTotal, List.of(aluguel, parcelaGeladeira, inativo));

        // 2500.00 - 700.00 - 150.00 = 1650.00 (inativo ignorado)
        assertThat(saldoLivre).isEqualTo(new BigDecimal("1650.00"));
    }

    @Test
    @DisplayName("Deve provisionar apenas compromissos cujo vencimento no mês ainda não ocorreu (evita desconto duplicado)")
    void deveProvisionarApenasCompromissosAindaNaoVencidosNoMes() {
        BigDecimal saldoTotal = new BigDecimal("2500.00");

        CompromissoRecorrente jaVenceuDia10 = new CompromissoRecorrente(
                1L, 100L, "Aluguel dia 10", new BigDecimal("700.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 10, true, LocalDate.of(2026, 1, 1)
        );
        CompromissoRecorrente venceDia20 = new CompromissoRecorrente(
                2L, 100L, "Internet dia 20", new BigDecimal("150.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 20, true, LocalDate.of(2026, 1, 1)
        );

        // No dia 10, o do dia 10 já foi liquidado no saldoTotal -> provisiona só o do dia 20
        BigDecimal saldoLivreDia10 = calculadora.calcularSaldoLivre(
                saldoTotal, List.of(jaVenceuDia10, venceDia20), LocalDate.of(2026, 11, 10)
        );
        assertThat(saldoLivreDia10).isEqualByComparingTo("2350.00");

        // No dia 5, ambos ainda vão vencer -> provisiona ambos (700 + 150 = 850)
        BigDecimal saldoLivreDia5 = calculadora.calcularSaldoLivre(
                saldoTotal, List.of(jaVenceuDia10, venceDia20), LocalDate.of(2026, 11, 5)
        );
        assertThat(saldoLivreDia5).isEqualByComparingTo("1650.00");
    }

    @Test
    @DisplayName("Deve tratar valores nulos com segurança ao calcular saldo livre e cota")
    void deveTratarValoresNulosComSeguranca() {
        BigDecimal saldoLivre = calculadora.calcularSaldoLivre(null, null);
        assertThat(saldoLivre).isEqualByComparingTo(BigDecimal.ZERO);

        BigDecimal cota = calculadora.calcularCotaDiariaBase(null, 10);
        assertThat(cota).isEqualByComparingTo(BigDecimal.ZERO);

        BigDecimal saldoRestante = calculadora.calcularSaldoDiarioRestanteHoje(null, null, null);
        assertThat(saldoRestante).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Princípio da prudência: compromisso futuro de ENTRADA não infla saldoLivre, mas aparece em receitasPrevistasMes")
    void naoDeveAnteciparReceitaFuturaNoSaldoLivre() {
        BigDecimal saldoTotal = new BigDecimal("5000.00");
        LocalDate hoje = LocalDate.of(2026, 12, 27);

        CompromissoRecorrente aluguel = new CompromissoRecorrente(
                1L, 100L, "Aluguel", new BigDecimal("1800.00"),
                TipoFluxo.SAIDA, TipoRecorrencia.INDEFINIDO, null, null, 30, true, LocalDate.of(2026, 1, 1)
        );
        CompromissoRecorrente salario = new CompromissoRecorrente(
                2L, 100L, "Salário", new BigDecimal("4000.00"),
                TipoFluxo.ENTRADA, TipoRecorrencia.INDEFINIDO, null, null, 29, true, LocalDate.of(2026, 1, 1)
        );

        BigDecimal saldoLivre = calculadora.calcularSaldoLivre(saldoTotal, List.of(aluguel, salario), hoje);
        BigDecimal provisionadoSaidas = calculadora.calcularTotalProvisionadoSaidas(List.of(aluguel, salario), hoje);
        BigDecimal receitasPrevistas = calculadora.calcularReceitasPrevistasMes(List.of(aluguel, salario), hoje);

        assertThat(saldoLivre).isEqualByComparingTo("3200.00");
        assertThat(provisionadoSaidas).isEqualByComparingTo("1800.00");
        assertThat(receitasPrevistas).isEqualByComparingTo("4000.00");
    }
}
