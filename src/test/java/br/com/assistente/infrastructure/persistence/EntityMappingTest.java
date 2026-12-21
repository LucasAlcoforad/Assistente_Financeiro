package br.com.assistente.infrastructure.persistence;

import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.CompromissoRecorrenteEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.LancamentoEntity;
import br.com.assistente.infrastructure.adapters.out.persistence.entity.UsuarioEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EntityMappingTest {

    @Test
    @DisplayName("UsuarioEntity deve mapear de e para domain com precisao")
    void testUsuarioEntityMapping() {
        LocalDate ref = LocalDate.of(2026, 11, 14);
        Usuario domain = new Usuario(1L, 123456L, "Lucas", new BigDecimal("1500.50"), ref, new BigDecimal("45.00"), new BigDecimal("10.00"));

        UsuarioEntity entity = UsuarioEntity.fromDomain(domain);

        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getIdTelegram()).isEqualTo(123456L);
        assertThat(entity.getNome()).isEqualTo("Lucas");
        assertThat(entity.getSaldoTotal()).isEqualByComparingTo("1500.50");
        assertThat(entity.getDataReferencia()).isEqualTo(ref);
        assertThat(entity.getTotalGastoHoje()).isEqualByComparingTo("45.00");
        assertThat(entity.getTotalGanhoHoje()).isEqualByComparingTo("10.00");
        assertThat(entity.getDataCriacao()).isNotNull();

        Usuario converted = entity.toDomain();
        assertThat(converted.getId()).isEqualTo(domain.getId());
        assertThat(converted.getIdTelegram()).isEqualTo(domain.getIdTelegram());
        assertThat(converted.getNome()).isEqualTo(domain.getNome());
        assertThat(converted.getSaldoTotal()).isEqualByComparingTo(domain.getSaldoTotal());
        assertThat(converted.getDataReferencia()).isEqualTo(domain.getDataReferencia());
        assertThat(converted.getTotalGastoHoje()).isEqualByComparingTo(domain.getTotalGastoHoje());
        assertThat(converted.getTotalGanhoHoje()).isEqualByComparingTo(domain.getTotalGanhoHoje());

        // Update
        Usuario updatedDomain = new Usuario(1L, 123456L, "Lucas Modificado", new BigDecimal("2000.00"), ref.plusDays(1), BigDecimal.ZERO, BigDecimal.ZERO);
        entity.updateFromDomain(updatedDomain);
        assertThat(entity.getNome()).isEqualTo("Lucas Modificado");
        assertThat(entity.getSaldoTotal()).isEqualByComparingTo("2000.00");
        assertThat(entity.getDataReferencia()).isEqualTo(ref.plusDays(1));
        assertThat(entity.getDataAtualizacao()).isNotNull();
    }

    @Test
    @DisplayName("LancamentoEntity deve mapear de e para domain com precisao")
    void testLancamentoEntityMapping() {
        LocalDateTime data = LocalDateTime.of(2026, 11, 14, 12, 30);
        Lancamento domain = new Lancamento(10L, 2L, TipoFluxo.SAIDA, Frequencia.DIARIO, new BigDecimal("35.50"), "Almoço", data, 7L);

        LancamentoEntity entity = LancamentoEntity.fromDomain(domain);

        assertThat(entity.getId()).isEqualTo(10L);
        assertThat(entity.getUsuarioId()).isEqualTo(2L);
        assertThat(entity.getTipoFluxo()).isEqualTo(TipoFluxo.SAIDA);
        assertThat(entity.getFrequencia()).isEqualTo(Frequencia.DIARIO);
        assertThat(entity.getValor()).isEqualByComparingTo("35.50");
        assertThat(entity.getDescricao()).isEqualTo("Almoço");
        assertThat(entity.getDataLancamento()).isEqualTo(data);
        assertThat(entity.getIdCompromissoOrigem()).isEqualTo(7L);

        Lancamento converted = entity.toDomain();
        assertThat(converted.getId()).isEqualTo(domain.getId());
        assertThat(converted.getUsuarioId()).isEqualTo(domain.getUsuarioId());
        assertThat(converted.getTipoFluxo()).isEqualTo(domain.getTipoFluxo());
        assertThat(converted.getFrequencia()).isEqualTo(domain.getFrequencia());
        assertThat(converted.getValor()).isEqualByComparingTo(domain.getValor());
        assertThat(converted.getDescricao()).isEqualTo(domain.getDescricao());
        assertThat(converted.getDataLancamento()).isEqualTo(domain.getDataLancamento());
        assertThat(converted.getIdCompromissoOrigem()).isEqualTo(domain.getIdCompromissoOrigem());
    }

    @Test
    @DisplayName("CompromissoRecorrenteEntity deve mapear de e para domain com precisao")
    void testCompromissoEntityMapping() {
        LocalDate dataInicio = LocalDate.of(2026, 11, 1);
        CompromissoRecorrente domain = new CompromissoRecorrente(5L, 3L, "Geladeira", new BigDecimal("450.00"), TipoFluxo.SAIDA, TipoRecorrencia.PARCELADO, 10, 8, 15, true, dataInicio);

        CompromissoRecorrenteEntity entity = CompromissoRecorrenteEntity.fromDomain(domain);

        assertThat(entity.getId()).isEqualTo(5L);
        assertThat(entity.getUsuarioId()).isEqualTo(3L);
        assertThat(entity.getDescricao()).isEqualTo("Geladeira");
        assertThat(entity.getValor()).isEqualByComparingTo("450.00");
        assertThat(entity.getTipoFluxo()).isEqualTo(TipoFluxo.SAIDA);
        assertThat(entity.getTipoRecorrencia()).isEqualTo(TipoRecorrencia.PARCELADO);
        assertThat(entity.getParcelasTotais()).isEqualTo(10);
        assertThat(entity.getParcelasRestantes()).isEqualTo(8);
        assertThat(entity.getDiaVencimento()).isEqualTo(15);
        assertThat(entity.isAtivo()).isTrue();
        assertThat(entity.getDataInicio()).isEqualTo(dataInicio);

        CompromissoRecorrente converted = entity.toDomain();
        assertThat(converted.getId()).isEqualTo(domain.getId());
        assertThat(converted.getUsuarioId()).isEqualTo(domain.getUsuarioId());
        assertThat(converted.getDescricao()).isEqualTo(domain.getDescricao());
        assertThat(converted.getValor()).isEqualByComparingTo(domain.getValor());
        assertThat(converted.getTipoFluxo()).isEqualTo(domain.getTipoFluxo());
        assertThat(converted.getTipoRecorrencia()).isEqualTo(domain.getTipoRecorrencia());
        assertThat(converted.getParcelasTotais()).isEqualTo(domain.getParcelasTotais());
        assertThat(converted.getParcelasRestantes()).isEqualTo(domain.getParcelasRestantes());
        assertThat(converted.getDiaVencimento()).isEqualTo(domain.getDiaVencimento());
        assertThat(converted.isAtivo()).isEqualTo(domain.isAtivo());
        assertThat(converted.getDataInicio()).isEqualTo(domain.getDataInicio());
    }
}
