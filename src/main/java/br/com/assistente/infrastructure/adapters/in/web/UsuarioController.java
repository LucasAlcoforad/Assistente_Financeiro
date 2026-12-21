package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase.RegistrarUsuarioCommand;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.web.dto.RegistroUsuarioRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ResumoDiarioResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.UsuarioResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuários", description = "Operações de onboarding, consulta e resumo financeiro do usuário")
public class UsuarioController {

    private final ObterResumoDiarioUseCase obterResumoDiarioUseCase;
    private final RegistrarUsuarioUseCase registrarUsuarioUseCase;
    private final boolean allowDateOverride;

    public UsuarioController(ObterResumoDiarioUseCase obterResumoDiarioUseCase,
                             RegistrarUsuarioUseCase registrarUsuarioUseCase,
                             @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.obterResumoDiarioUseCase = obterResumoDiarioUseCase;
        this.registrarUsuarioUseCase = registrarUsuarioUseCase;
        this.allowDateOverride = allowDateOverride;
    }

    @GetMapping("/me/resumo")
    @Operation(summary = "Obter resumo financeiro diário",
            description = "Retorna os saldos consolidados de hoje (Saldo Total, Saldo Livre, Cota Diária Base, Saldo Diário Restante de Hoje, Gastos de Hoje e Dias Restantes do Mês). Aciona o Lazy Rollover sob demanda se o dia ou mês tiver virado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumo diário obtido com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<ResumoDiarioResponseDto> obterResumoMe(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(description = "Data simulada (YYYY-MM-DD) para testar virada de dia/mês em ambiente dev")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        LocalDate dataRef = allowDateOverride ? dataSimulada : null;
        ResumoDiario resumo = obterResumoDiarioUseCase.executar(idTelegram, dataRef);
        return ResponseEntity.ok(ResumoDiarioResponseDto.fromDomain(resumo));
    }

    @GetMapping("/resumo")
    @Operation(summary = "Obter resumo financeiro (alias)",
            description = "Endpoint alternativo com o mesmo comportamento de /me/resumo.")
    public ResponseEntity<ResumoDiarioResponseDto> obterResumo(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        return obterResumoMe(idTelegram, dataSimulada);
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar ou atualizar usuário",
            description = "Registra um novo usuário com saldo inicial ou atualiza os dados cadastrais.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário registrado/atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido")
    })
    public ResponseEntity<UsuarioResponseDto> registrar(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Valid @RequestBody RegistroUsuarioRequestDto dto) {
        Usuario salvo = registrarUsuarioUseCase.executar(
                new RegistrarUsuarioCommand(idTelegram, dto.nome(), dto.saldoTotal())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponseDto.fromDomain(salvo));
    }
}
