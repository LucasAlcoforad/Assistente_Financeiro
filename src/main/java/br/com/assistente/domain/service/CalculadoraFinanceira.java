package br.com.assistente.domain.service;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class CalculadoraFinanceira {

    public int calcularDiasRestantesNoMes(LocalDate hoje) {
        int ultimoDiaDoMes = hoje.lengthOfMonth();
        return ultimoDiaDoMes - hoje.getDayOfMonth() + 1;
    }

    public BigDecimal calcularCotaDiariaBase(BigDecimal saldoLivre, int diasRestantes) {
        if (diasRestantes <= 0) {
            throw new IllegalArgumentException("Dias restantes deve ser maior que zero: " + diasRestantes);
        }
        BigDecimal saldo = saldoLivre != null ? saldoLivre : BigDecimal.ZERO;
        return saldo.divide(BigDecimal.valueOf(diasRestantes), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularSaldoDiarioRestanteHoje(BigDecimal cotaBase, BigDecimal gastosHoje, BigDecimal ganhosHoje) {
        BigDecimal cota = cotaBase != null ? cotaBase : BigDecimal.ZERO;
        BigDecimal gastos = gastosHoje != null ? gastosHoje : BigDecimal.ZERO;
        BigDecimal ganhos = ganhosHoje != null ? ganhosHoje : BigDecimal.ZERO;
        return cota.subtract(gastos).add(ganhos).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularSaldoLivre(BigDecimal saldoTotal, List<CompromissoRecorrente> compromissos) {
        return calcularSaldoLivre(saldoTotal, compromissos, null);
    }

    public BigDecimal calcularSaldoLivre(BigDecimal saldoTotal, List<CompromissoRecorrente> compromissos, LocalDate hoje) {
        BigDecimal saldo = saldoTotal != null ? saldoTotal : BigDecimal.ZERO;
        BigDecimal totalSaidasProvisionadas = calcularTotalProvisionadoSaidas(compromissos, hoje);
        return saldo.subtract(totalSaidasProvisionadas).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularTotalProvisionadoSaidas(List<CompromissoRecorrente> compromissos, LocalDate hoje) {
        BigDecimal total = BigDecimal.ZERO;
        if (compromissos != null) {
            for (CompromissoRecorrente c : compromissos) {
                if (c != null && c.estaPendenteNoMes(hoje) && c.getTipoFluxo() == TipoFluxo.SAIDA) {
                    total = total.add(c.getValor());
                }
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularReceitasPrevistasMes(List<CompromissoRecorrente> compromissos, LocalDate hoje) {
        BigDecimal total = BigDecimal.ZERO;
        if (compromissos != null) {
            for (CompromissoRecorrente c : compromissos) {
                if (c != null && c.estaPendenteNoMes(hoje) && c.getTipoFluxo() == TipoFluxo.ENTRADA) {
                    total = total.add(c.getValor());
                }
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
