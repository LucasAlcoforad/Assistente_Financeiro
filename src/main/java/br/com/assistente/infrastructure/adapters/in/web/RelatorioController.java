package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.ports.in.ObterAnalisePeriodoUseCase;
import br.com.assistente.domain.vo.AnalisePeriodo;
import br.com.assistente.infrastructure.adapters.in.web.dto.AnalisePeriodoResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/relatorios")
@Tag(name = "Relatórios", description = "Análises de fluxo de caixa, dias de prejuízo e fontes por categoria")
public class RelatorioController {

    private final ObterAnalisePeriodoUseCase obterAnalisePeriodoUseCase;
    private final boolean allowDateOverride;

    public RelatorioController(ObterAnalisePeriodoUseCase obterAnalisePeriodoUseCase,
                               @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.obterAnalisePeriodoUseCase = obterAnalisePeriodoUseCase;
        this.allowDateOverride = allowDateOverride;
    }

    @GetMapping("/analise")
    @Operation(summary = "Obter análise financeira consolidada do período")
    public ResponseEntity<AnalisePeriodoResponseDto> obterAnalise(
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        LocalDate hoje = allowDateOverride ? dataSimulada : null;
        AnalisePeriodo analise = obterAnalisePeriodoUseCase.executar(idTelegram, dataInicio, dataFim, hoje);
        return ResponseEntity.ok(AnalisePeriodoResponseDto.fromDomain(analise));
    }
}
