package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.vo.AnalisePeriodo;
import br.com.assistente.domain.vo.AnalisePeriodo.DiaAnalise;
import br.com.assistente.domain.vo.AnalisePeriodo.FonteCategoria;
import br.com.assistente.domain.vo.AnalisePeriodo.ResumoMensal;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.domain.vo.TipoRecorrencia;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AnalisePeriodoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.DiaAnaliseProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.FonteCategoriaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.FrequenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ResumoDiarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ResumoMensalProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoFluxoProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.TipoRecorrenciaProto;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class GrpcMapper {

    private GrpcMapper() {
    }

    public static BigDecimal centavosToBigDecimal(long centavos) {
        return BigDecimal.valueOf(centavos, 2);
    }

    public static long bigDecimalToCentavos(BigDecimal valor) {
        BigDecimal safe = valor != null ? valor : BigDecimal.ZERO;
        return safe.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public static LocalDate parseIsoDateOrNull(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Campo " + fieldName + " deve estar no formato YYYY-MM-DD.");
        }
    }

    public static TipoFluxo toDomain(TipoFluxoProto proto) {
        if (proto == null) {
            throw new RegraNegocioException("Tipo de fluxo é obrigatório.");
        }
        return switch (proto) {
            case ENTRADA -> TipoFluxo.ENTRADA;
            case SAIDA -> TipoFluxo.SAIDA;
            default -> throw new RegraNegocioException("Tipo de fluxo inválido (informe ENTRADA ou SAIDA).");
        };
    }

    public static TipoFluxoProto toProto(TipoFluxo domain) {
        if (domain == null) {
            return TipoFluxoProto.TIPO_FLUXO_UNSPECIFIED;
        }
        return switch (domain) {
            case ENTRADA -> TipoFluxoProto.ENTRADA;
            case SAIDA -> TipoFluxoProto.SAIDA;
        };
    }

    public static Frequencia toDomain(FrequenciaProto proto) {
        if (proto == null) {
            throw new RegraNegocioException("Frequência é obrigatória.");
        }
        return switch (proto) {
            case DIARIO -> Frequencia.DIARIO;
            case MENSAL -> Frequencia.MENSAL;
            default -> throw new RegraNegocioException("Frequência inválida (informe DIARIO ou MENSAL).");
        };
    }

    public static FrequenciaProto toProto(Frequencia domain) {
        if (domain == null) {
            return FrequenciaProto.FREQUENCIA_UNSPECIFIED;
        }
        return switch (domain) {
            case DIARIO -> FrequenciaProto.DIARIO;
            case MENSAL -> FrequenciaProto.MENSAL;
        };
    }

    public static TipoRecorrencia toDomain(TipoRecorrenciaProto proto) {
        if (proto == null) {
            throw new RegraNegocioException("Tipo de recorrência é obrigatório.");
        }
        return switch (proto) {
            case INDEFINIDO -> TipoRecorrencia.INDEFINIDO;
            case PARCELADO -> TipoRecorrencia.PARCELADO;
            default -> throw new RegraNegocioException("Tipo de recorrência inválido (informe INDEFINIDO ou PARCELADO).");
        };
    }

    public static TipoRecorrenciaProto toProto(TipoRecorrencia domain) {
        if (domain == null) {
            return TipoRecorrenciaProto.TIPO_RECORRENCIA_UNSPECIFIED;
        }
        return switch (domain) {
            case INDEFINIDO -> TipoRecorrenciaProto.INDEFINIDO;
            case PARCELADO -> TipoRecorrenciaProto.PARCELADO;
        };
    }

    public static UsuarioResponse toUsuarioResponse(Usuario usuario) {
        UsuarioResponse.Builder builder = UsuarioResponse.newBuilder()
                .setId(usuario.getId() != null ? usuario.getId() : 0L)
                .setIdTelegram(usuario.getIdTelegram() != null ? usuario.getIdTelegram() : 0L)
                .setNome(usuario.getNome() != null ? usuario.getNome() : "")
                .setSaldoTotalCentavos(bigDecimalToCentavos(usuario.getSaldoTotal()))
                .setTotalGastoHojeCentavos(bigDecimalToCentavos(usuario.getTotalGastoHoje()))
                .setTotalGanhoHojeCentavos(bigDecimalToCentavos(usuario.getTotalGanhoHoje()));
        if (usuario.getDataReferencia() != null) {
            builder.setDataReferencia(usuario.getDataReferencia().format(DateTimeFormatter.ISO_LOCAL_DATE));
        }
        return builder.build();
    }

    public static ResumoDiarioResponse toResumoDiarioResponse(ResumoDiario resumo) {
        BigDecimal deficitMensal = resumo.saldoLivre() != null && resumo.saldoLivre().compareTo(BigDecimal.ZERO) < 0
                ? resumo.saldoLivre().abs()
                : BigDecimal.ZERO;
        ResumoDiarioResponse.Builder builder = ResumoDiarioResponse.newBuilder()
                .setIdTelegram(resumo.idTelegram() != null ? resumo.idTelegram() : 0L)
                .setSaldoTotalCentavos(bigDecimalToCentavos(resumo.saldoTotal()))
                .setSaldoLivreCentavos(bigDecimalToCentavos(resumo.saldoLivre()))
                .setCotaDiariaBaseCentavos(bigDecimalToCentavos(resumo.cotaDiariaBase()))
                .setSaldoDiarioRestanteHojeCentavos(bigDecimalToCentavos(resumo.saldoDiarioRestanteHoje()))
                .setTotalGastoHojeCentavos(bigDecimalToCentavos(resumo.totalGastoHoje()))
                .setTotalGanhoHojeCentavos(bigDecimalToCentavos(resumo.totalGanhoHoje()))
                .setDiasRestantesMes(resumo.diasRestantesMes())
                .setTotalProvisionadoSaidasCentavos(bigDecimalToCentavos(resumo.totalProvisionadoSaidas()))
                .setReceitasPrevistasMesCentavos(bigDecimalToCentavos(resumo.receitasPrevistasMes()))
                .setSaldoProjetadoFimMesCentavos(bigDecimalToCentavos(resumo.saldoProjetadoFimMes()))
                .setDeficitMensalCentavos(bigDecimalToCentavos(deficitMensal))
                .setMoeda("BRL")
                .setFusoHorario(FusoHorario.BRASILIA.getId());
        if (resumo.dataReferencia() != null) {
            builder.setDataReferencia(resumo.dataReferencia().format(DateTimeFormatter.ISO_LOCAL_DATE));
        }
        return builder.build();
    }

    public static LancamentoResponse toLancamentoResponse(Lancamento lancamento) {
        LancamentoResponse.Builder builder = LancamentoResponse.newBuilder()
                .setId(lancamento.getId() != null ? lancamento.getId() : 0L)
                .setUsuarioId(lancamento.getUsuarioId() != null ? lancamento.getUsuarioId() : 0L)
                .setTipoFluxo(toProto(lancamento.getTipoFluxo()))
                .setFrequencia(toProto(lancamento.getFrequencia()))
                .setValorCentavos(bigDecimalToCentavos(lancamento.getValor()))
                .setDescricao(lancamento.getDescricao() != null ? lancamento.getDescricao() : "");
        if (lancamento.getDataLancamento() != null) {
            builder.setDataLancamento(
                    lancamento.getDataLancamento().atZone(FusoHorario.BRASILIA)
                            .toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            );
        }
        if (lancamento.getIdCompromissoOrigem() != null) {
            builder.setIdCompromissoOrigem(lancamento.getIdCompromissoOrigem());
        }
        if (lancamento.getCategoria() != null) {
            builder.setCategoria(lancamento.getCategoria());
        }
        return builder.build();
    }

    public static CompromissoResponse toCompromissoResponse(CompromissoRecorrente compromisso) {
        LocalDate hoje = LocalDate.now(FusoHorario.BRASILIA);
        boolean pendenteMes = compromisso.estaPendenteNoMes(hoje);
        boolean liquidadoMes = compromisso.isAtivo() && !pendenteMes;

        CompromissoResponse.Builder builder = CompromissoResponse.newBuilder()
                .setId(compromisso.getId() != null ? compromisso.getId() : 0L)
                .setUsuarioId(compromisso.getUsuarioId() != null ? compromisso.getUsuarioId() : 0L)
                .setDescricao(compromisso.getDescricao() != null ? compromisso.getDescricao() : "")
                .setValorCentavos(bigDecimalToCentavos(compromisso.getValor()))
                .setTipoFluxo(toProto(compromisso.getTipoFluxo()))
                .setTipoRecorrencia(toProto(compromisso.getTipoRecorrencia()))
                .setAtivo(compromisso.isAtivo())
                .setLiquidadoNoMesAtual(liquidadoMes);
        if (compromisso.getParcelasTotais() != null) {
            builder.setParcelasTotais(compromisso.getParcelasTotais());
        }
        if (compromisso.getParcelasRestantes() != null) {
            builder.setParcelasRestantes(compromisso.getParcelasRestantes());
        }
        if (compromisso.getDiaVencimento() != null) {
            builder.setDiaVencimento(compromisso.getDiaVencimento());
        }
        if (compromisso.getDataInicio() != null) {
            builder.setDataInicio(compromisso.getDataInicio().format(DateTimeFormatter.ISO_LOCAL_DATE));
        }
        if (compromisso.getCategoria() != null) {
            builder.setCategoria(compromisso.getCategoria());
        }
        if (compromisso.getTipoRecorrencia() == TipoRecorrencia.PARCELADO
                && compromisso.getParcelasTotais() != null
                && compromisso.getParcelasRestantes() != null) {
            int restantes = compromisso.getParcelasRestantes();
            int totais = compromisso.getParcelasTotais();
            if (compromisso.getValor() != null) {
                builder.setValorTotalRestanteCentavos(
                        bigDecimalToCentavos(compromisso.getValor().multiply(BigDecimal.valueOf(restantes)))
                );
            }
            int pagas = Math.max(0, totais - restantes);
            int parcelaAtual = restantes == 0 ? totais : Math.min(totais, pagas + 1);
            builder.setParcelaAtual(parcelaAtual);
            if (restantes > 0) {
                YearMonth mesAtual = YearMonth.from(hoje);
                int mesesAdicionais = pendenteMes ? (restantes - 1) : restantes;
                LocalDate termino = compromisso.vencimentoNoMes(mesAtual.plusMonths(mesesAdicionais));
                builder.setDataTerminoPrevista(termino.format(DateTimeFormatter.ISO_LOCAL_DATE));
            }
        }
        return builder.build();
    }

    public static AnalisePeriodoResponse toAnalisePeriodoResponse(AnalisePeriodo analise) {
        AnalisePeriodoResponse.Builder builder = AnalisePeriodoResponse.newBuilder()
                .setDataInicio(analise.dataInicio().format(DateTimeFormatter.ISO_LOCAL_DATE))
                .setDataFim(analise.dataFim().format(DateTimeFormatter.ISO_LOCAL_DATE))
                .setTotalEntradasCentavos(bigDecimalToCentavos(analise.totalEntradas()))
                .setTotalSaidasCentavos(bigDecimalToCentavos(analise.totalSaidas()))
                .setFluxoLiquidoPeriodoCentavos(bigDecimalToCentavos(analise.fluxoLiquidoPeriodo()))
                .setTotalDiasPrejuizo(analise.totalDiasPrejuizo())
                .setEntradasMensaisCentavos(bigDecimalToCentavos(analise.entradasMensais()))
                .setEntradasDiariasCentavos(bigDecimalToCentavos(analise.entradasDiarias()))
                .setSaidasMensaisCentavos(bigDecimalToCentavos(analise.saidasMensais()))
                .setSaidasDiariasCentavos(bigDecimalToCentavos(analise.saidasDiarias()));

        for (DiaAnalise d : analise.dias()) {
            DiaAnaliseProto.Builder db = DiaAnaliseProto.newBuilder()
                    .setData(d.data().format(DateTimeFormatter.ISO_LOCAL_DATE))
                    .setEntradasCentavos(bigDecimalToCentavos(d.entradas()))
                    .setSaidasCentavos(bigDecimalToCentavos(d.saidas()))
                    .setFluxoLiquidoCentavos(bigDecimalToCentavos(d.fluxoLiquido()))
                    .setGastoDiarioCentavos(bigDecimalToCentavos(d.gastoDiario()))
                    .setGanhoDiarioCentavos(bigDecimalToCentavos(d.ganhoDiario()))
                    .setEstourouCota(d.estourouCota());
            if (d.cotaInicial() != null) {
                db.setCotaInicialCentavos(bigDecimalToCentavos(d.cotaInicial()));
            }
            if (d.saldoDiarioFinal() != null) {
                db.setSaldoDiarioFinalCentavos(bigDecimalToCentavos(d.saldoDiarioFinal()));
            }
            if (d.saldoTotalFechamento() != null) {
                db.setSaldoTotalFechamentoCentavos(bigDecimalToCentavos(d.saldoTotalFechamento()));
            }
            builder.addDias(db.build());
        }

        for (FonteCategoria f : analise.fontesEntrada()) {
            builder.addFontesEntrada(toFonteProto(f));
        }
        for (FonteCategoria f : analise.fontesSaida()) {
            builder.addFontesSaida(toFonteProto(f));
        }
        for (ResumoMensal m : analise.resumoMensal()) {
            builder.addResumoMensal(ResumoMensalProto.newBuilder()
                    .setMes(m.mes())
                    .setEntradasCentavos(bigDecimalToCentavos(m.entradas()))
                    .setSaidasCentavos(bigDecimalToCentavos(m.saidas()))
                    .setFluxoLiquidoCentavos(bigDecimalToCentavos(m.fluxoLiquido()))
                    .build());
        }
        return builder.build();
    }

    private static FonteCategoriaProto toFonteProto(FonteCategoria fonte) {
        return FonteCategoriaProto.newBuilder()
                .setCategoria(fonte.categoria())
                .setTotalCentavos(bigDecimalToCentavos(fonte.total()))
                .setQuantidade(fonte.quantidade())
                .setPercentual(fonte.percentual().toPlainString())
                .build();
    }
}
