package br.com.assistente.infrastructure.adapters.out.persistence.entity;

import br.com.assistente.domain.model.HistoricoDiario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "TB_HISTORICO_DIARIO")
public class HistoricoDiarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historico")
    private Long id;

    @Column(name = "id_usuario", nullable = false)
    private Long usuarioId;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "cota_inicial", precision = 19, scale = 2)
    private BigDecimal cotaInicial;

    @Column(name = "saldo_gasto_dia", precision = 19, scale = 2)
    private BigDecimal saldoGastoDia;

    @Column(name = "saldo_ganho_dia", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoGanhoDia;

    @Column(name = "saldo_total_fechamento", precision = 19, scale = 2)
    private BigDecimal saldoTotalFechamento;

    public HistoricoDiarioEntity() {
    }

    public static HistoricoDiarioEntity fromDomain(HistoricoDiario h) {
        HistoricoDiarioEntity entity = new HistoricoDiarioEntity();
        entity.id = h.getId();
        entity.usuarioId = h.getUsuarioId();
        entity.dataReferencia = h.getDataReferencia();
        entity.cotaInicial = h.getCotaInicial();
        entity.saldoGastoDia = h.getSaldoGastoDia();
        entity.saldoGanhoDia = h.getSaldoGanhoDia();
        entity.saldoTotalFechamento = h.getSaldoTotalFechamento();
        return entity;
    }

    public void updateFromDomain(HistoricoDiario h) {
        this.cotaInicial = h.getCotaInicial();
        this.saldoGastoDia = h.getSaldoGastoDia();
        this.saldoGanhoDia = h.getSaldoGanhoDia();
        this.saldoTotalFechamento = h.getSaldoTotalFechamento();
    }

    public HistoricoDiario toDomain() {
        return new HistoricoDiario(
                this.id,
                this.usuarioId,
                this.dataReferencia,
                this.cotaInicial,
                this.saldoGastoDia,
                this.saldoGanhoDia,
                this.saldoTotalFechamento
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
