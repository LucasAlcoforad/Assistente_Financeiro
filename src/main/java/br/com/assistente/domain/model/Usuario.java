package br.com.assistente.domain.model;

import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class Usuario {
    private Long id;
    private Long idTelegram;
    private String nome;
    private BigDecimal saldoTotal;
    private LocalDate dataReferencia;
    private BigDecimal totalGastoHoje;
    private BigDecimal totalGanhoHoje;

    public Usuario(Long id, Long idTelegram, String nome, BigDecimal saldoTotal, LocalDate dataReferencia) {
        this.id = id;
        this.idTelegram = idTelegram;
        this.nome = nome;
        this.saldoTotal = saldoTotal != null ? saldoTotal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.dataReferencia = dataReferencia != null ? dataReferencia : LocalDate.now(FusoHorario.BRASILIA);
        this.totalGastoHoje = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.totalGanhoHoje = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public Usuario(Long id, Long idTelegram, String nome, BigDecimal saldoTotal, LocalDate dataReferencia,
                   BigDecimal totalGastoHoje, BigDecimal totalGanhoHoje) {
        this.id = id;
        this.idTelegram = idTelegram;
        this.nome = nome;
        this.saldoTotal = saldoTotal != null ? saldoTotal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.dataReferencia = dataReferencia != null ? dataReferencia : LocalDate.now(FusoHorario.BRASILIA);
        this.totalGastoHoje = totalGastoHoje != null ? totalGastoHoje.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.totalGanhoHoje = totalGanhoHoje != null ? totalGanhoHoje.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public void adicionarLancamento(Lancamento lancamento) {
        BigDecimal valor = lancamento.getValor().setScale(2, RoundingMode.HALF_UP);

        if (lancamento.getTipoFluxo() == TipoFluxo.SAIDA) {
            this.saldoTotal = this.saldoTotal.subtract(valor);
            if (lancamento.getFrequencia() == Frequencia.DIARIO) {
                this.totalGastoHoje = this.totalGastoHoje.add(valor);
            }
        } else if (lancamento.getTipoFluxo() == TipoFluxo.ENTRADA) {
            this.saldoTotal = this.saldoTotal.add(valor);
            if (lancamento.getFrequencia() == Frequencia.DIARIO) {
                this.totalGanhoHoje = this.totalGanhoHoje.add(valor);
            }
        }
    }

    public void reverterLancamento(Lancamento lancamento, boolean ehDaDataReferenciaAtual) {
        BigDecimal valor = lancamento.getValor().setScale(2, RoundingMode.HALF_UP);

        if (lancamento.getTipoFluxo() == TipoFluxo.SAIDA) {
            this.saldoTotal = this.saldoTotal.add(valor);
            if (ehDaDataReferenciaAtual && lancamento.getFrequencia() == Frequencia.DIARIO) {
                this.totalGastoHoje = this.totalGastoHoje.subtract(valor).max(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        } else if (lancamento.getTipoFluxo() == TipoFluxo.ENTRADA) {
            this.saldoTotal = this.saldoTotal.subtract(valor);
            if (ehDaDataReferenciaAtual && lancamento.getFrequencia() == Frequencia.DIARIO) {
                this.totalGanhoHoje = this.totalGanhoHoje.subtract(valor).max(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    public boolean processarRollover(LocalDate hoje, List<CompromissoRecorrente> compromissos) {
        if (!hoje.isAfter(this.dataReferencia)) {
            return false;
        }
        processarRolloverComLiquidacoes(hoje, compromissos);
        return true;
    }

    public List<Lancamento> processarRolloverComLiquidacoes(LocalDate hoje, List<CompromissoRecorrente> compromissos) {
        List<Lancamento> liquidacoes = new ArrayList<>();
        if (!hoje.isAfter(this.dataReferencia)) {
            return liquidacoes;
        }

        LocalDate dataAnterior = this.dataReferencia;
        if (compromissos != null) {
            YearMonth mesCursor = YearMonth.from(dataAnterior);
            YearMonth mesFinal = YearMonth.from(hoje);

            while (!mesCursor.isAfter(mesFinal)) {
                for (CompromissoRecorrente compromisso : compromissos) {
                    if (compromisso == null || !compromisso.isAtivo() || compromisso.getValor() == null) {
                        continue;
                    }
                    LocalDate vencimento = compromisso.vencimentoNoMes(mesCursor);
                    boolean dentroDaJanela = vencimento.isAfter(dataAnterior) && !vencimento.isAfter(hoje);
                    boolean aposInicio = compromisso.getDataInicio() == null || !vencimento.isBefore(compromisso.getDataInicio());

                    if (dentroDaJanela && aposInicio) {
                        Lancamento lancamento = new Lancamento(
                                null,
                                this.id,
                                compromisso.getTipoFluxo(),
                                Frequencia.MENSAL,
                                compromisso.getValor(),
                                compromisso.getDescricao(),
                                compromisso.getCategoria(),
                                vencimento.atStartOfDay(),
                                compromisso.getId()
                        );
                        adicionarLancamento(lancamento);
                        compromisso.decrementarParcela();
                        liquidacoes.add(lancamento);
                    }
                }
                mesCursor = mesCursor.plusMonths(1);
            }
        }

        this.totalGastoHoje = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.totalGanhoHoje = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.dataReferencia = hoje;
        return liquidacoes;
    }

    public Long getId() {
        return id;
    }

    public Long getIdTelegram() {
        return idTelegram;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getSaldoTotal() {
        return saldoTotal;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public BigDecimal getTotalGastoHoje() {
        return totalGastoHoje;
    }

    public BigDecimal getTotalGanhoHoje() {
        return totalGanhoHoje;
    }
}
