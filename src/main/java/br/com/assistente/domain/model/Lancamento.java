package br.com.assistente.domain.model;

import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Lancamento {
    private Long id;
    private Long usuarioId;
    private TipoFluxo tipoFluxo;
    private Frequencia frequencia;
    private BigDecimal valor;
    private String descricao;
    private String categoria;
    private LocalDateTime dataLancamento;
    private Long idCompromissoOrigem;

    public Lancamento(Long id, Long usuarioId, TipoFluxo tipoFluxo, Frequencia frequencia,
                      BigDecimal valor, String descricao, LocalDateTime dataLancamento,
                      Long idCompromissoOrigem) {
        this(id, usuarioId, tipoFluxo, frequencia, valor, descricao, null, dataLancamento, idCompromissoOrigem);
    }

    public Lancamento(Long id, Long usuarioId, TipoFluxo tipoFluxo, Frequencia frequencia,
                      BigDecimal valor, String descricao, String categoria, LocalDateTime dataLancamento,
                      Long idCompromissoOrigem) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.tipoFluxo = tipoFluxo;
        this.frequencia = frequencia;
        this.valor = valor;
        this.descricao = descricao;
        this.categoria = normalizarCategoria(categoria);
        this.dataLancamento = dataLancamento != null ? dataLancamento : LocalDateTime.now(FusoHorario.BRASILIA);
        this.idCompromissoOrigem = idCompromissoOrigem;
    }

    private static String normalizarCategoria(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return null;
        }
        return categoria.trim();
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public TipoFluxo getTipoFluxo() {
        return tipoFluxo;
    }

    public Frequencia getFrequencia() {
        return frequencia;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public LocalDateTime getDataLancamento() {
        return dataLancamento;
    }

    public Long getIdCompromissoOrigem() {
        return idCompromissoOrigem;
    }
}
