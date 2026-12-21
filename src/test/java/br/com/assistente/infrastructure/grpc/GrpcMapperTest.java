package br.com.assistente.infrastructure.grpc;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import br.com.assistente.infrastructure.adapters.in.grpc.GrpcMapper;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.FrequenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoFluxoProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoRecorrenciaProto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrpcMapperTest {

    @Test
    void deveConverterCentavosParaBigDecimalEViceVersaComPrecisaoExata() {
        assertThat(GrpcMapper.centavosToBigDecimal(3550L)).isEqualByComparingTo("35.50");
        assertThat(GrpcMapper.centavosToBigDecimal(-12075L)).isEqualByComparingTo("-120.75");
        assertThat(GrpcMapper.centavosToBigDecimal(0L)).isEqualByComparingTo("0.00");

        assertThat(GrpcMapper.bigDecimalToCentavos(new BigDecimal("35.50"))).isEqualTo(3550L);
        assertThat(GrpcMapper.bigDecimalToCentavos(new BigDecimal("-120.75"))).isEqualTo(-12075L);
        assertThat(GrpcMapper.bigDecimalToCentavos(null)).isEqualTo(0L);
    }

    @Test
    void deveConverterEnumsValidosERejeitarUnspecified() {
        assertThat(GrpcMapper.toDomain(TipoFluxoProto.ENTRADA)).isEqualTo(TipoFluxo.ENTRADA);
        assertThat(GrpcMapper.toDomain(TipoFluxoProto.SAIDA)).isEqualTo(TipoFluxo.SAIDA);
        assertThat(GrpcMapper.toDomain(FrequenciaProto.DIARIO)).isEqualTo(Frequencia.DIARIO);
        assertThat(GrpcMapper.toDomain(FrequenciaProto.MENSAL)).isEqualTo(Frequencia.MENSAL);
        assertThat(GrpcMapper.toDomain(TipoRecorrenciaProto.INDEFINIDO)).isEqualTo(TipoRecorrencia.INDEFINIDO);
        assertThat(GrpcMapper.toDomain(TipoRecorrenciaProto.PARCELADO)).isEqualTo(TipoRecorrencia.PARCELADO);

        assertThatThrownBy(() -> GrpcMapper.toDomain(TipoFluxoProto.TIPO_FLUXO_UNSPECIFIED))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> GrpcMapper.toDomain(FrequenciaProto.FREQUENCIA_UNSPECIFIED))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> GrpcMapper.toDomain(TipoRecorrenciaProto.TIPO_RECORRENCIA_UNSPECIFIED))
                .isInstanceOf(RegraNegocioException.class);
    }
}
