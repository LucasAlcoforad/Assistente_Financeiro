package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.ports.in.ObterAnalisePeriodoUseCase;
import br.com.assistente.domain.vo.AnalisePeriodo;
import br.com.assistente.infrastructure.adapters.in.web.dto.AnalisePeriodoResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(value = "/api/v1/relatorios", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Relatórios", description = "Análises de fluxo de caixa, dias de prejuízo, resumo mensal e fontes por categoria")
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
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análise financeira retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Intervalo de datas ou parâmetros inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<AnalisePeriodoResponseDto> obterAnalise(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        LocalDate hoje = allowDateOverride ? dataSimulada : null;
        AnalisePeriodo analise = obterAnalisePeriodoUseCase.executar(idTelegram, dataInicio, dataFim, hoje);
        return ResponseEntity.ok(AnalisePeriodoResponseDto.fromDomain(analise));
    }
}
