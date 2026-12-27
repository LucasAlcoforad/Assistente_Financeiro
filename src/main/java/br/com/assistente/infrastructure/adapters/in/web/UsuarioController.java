package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.AjustarSaldoCommand;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.ResultadoAjusteSaldo;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase.AtualizarPerfilCommand;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase.RegistrarUsuarioCommand;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.web.dto.AjusteSaldoRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.AjusteSaldoResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.AtualizarPerfilRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.RegistroUsuarioRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ResumoDiarioResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.UsuarioResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(value = "/api/v1/usuarios", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Usuários", description = "Operações de onboarding, perfil, ajuste de saldo e resumo financeiro do usuário")
public class UsuarioController {

    private final ObterResumoDiarioUseCase obterResumoDiarioUseCase;
    private final RegistrarUsuarioUseCase registrarUsuarioUseCase;
    private final AtualizarPerfilUsuarioUseCase atualizarPerfilUsuarioUseCase;
    private final AjustarSaldoUsuarioUseCase ajustarSaldoUsuarioUseCase;
    private final UsuarioRepositoryPort usuarioRepository;
    private final boolean allowDateOverride;

    public UsuarioController(ObterResumoDiarioUseCase obterResumoDiarioUseCase,
                             RegistrarUsuarioUseCase registrarUsuarioUseCase,
                             AtualizarPerfilUsuarioUseCase atualizarPerfilUsuarioUseCase,
                             AjustarSaldoUsuarioUseCase ajustarSaldoUsuarioUseCase,
                             UsuarioRepositoryPort usuarioRepository,
                             @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.obterResumoDiarioUseCase = obterResumoDiarioUseCase;
        this.registrarUsuarioUseCase = registrarUsuarioUseCase;
        this.atualizarPerfilUsuarioUseCase = atualizarPerfilUsuarioUseCase;
        this.ajustarSaldoUsuarioUseCase = ajustarSaldoUsuarioUseCase;
        this.usuarioRepository = usuarioRepository;
        this.allowDateOverride = allowDateOverride;
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar dados do usuário autenticado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Dados do usuário retornados com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<UsuarioResponseDto> obterMe(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));
        return ResponseEntity.ok(UsuarioResponseDto.fromDomain(usuario));
    }

    @GetMapping("/me/resumo")
    @Operation(summary = "Obter resumo financeiro diário",
            description = "Retorna os saldos consolidados de hoje (Saldo Total, Saldo Livre, Cota Diária Base, Saldo Diário Restante de Hoje, Provisão, Receitas Previstas e Dias Restantes do Mês). Aciona o Lazy Rollover sob demanda se o dia ou mês tiver virado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumo diário obtido com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<ResumoDiarioResponseDto> obterResumoMe(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        LocalDate dataRef = allowDateOverride ? dataSimulada : null;
        ResumoDiario resumo = obterResumoDiarioUseCase.executar(idTelegram, dataRef);
        return ResponseEntity.ok(ResumoDiarioResponseDto.fromDomain(resumo));
    }

    @GetMapping("/resumo")
    @Operation(hidden = true)
    public ResponseEntity<ResumoDiarioResponseDto> obterResumo(
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        return obterResumoMe(idTelegram, dataSimulada);
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar novo usuário",
            description = "Realiza o onboarding de um novo usuário com saldo inicial. Retorna 409 Conflict se o usuário já estiver cadastrado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário registrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "409", description = "Usuário já cadastrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<UsuarioResponseDto> registrar(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Valid @RequestBody RegistroUsuarioRequestDto dto) {
        Usuario salvo = registrarUsuarioUseCase.executar(
                new RegistrarUsuarioCommand(idTelegram, dto.nome(), dto.saldoTotal())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponseDto.fromDomain(salvo));
    }

    @PatchMapping("/me")
    @Operation(summary = "Atualizar perfil do usuário",
            description = "Atualiza dados cadastrais do usuário (como o nome) sem alterar o saldo total.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<UsuarioResponseDto> atualizarPerfil(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Valid @RequestBody AtualizarPerfilRequestDto dto) {
        Usuario salvo = atualizarPerfilUsuarioUseCase.executar(
                new AtualizarPerfilCommand(idTelegram, dto.nome())
        );
        return ResponseEntity.ok(UsuarioResponseDto.fromDomain(salvo));
    }

    @PostMapping("/me/ajuste-saldo")
    @Operation(summary = "Ajustar saldo total com trilha contábil",
            description = "Ajusta o saldo total do usuário para o valor informado e registra automaticamente um lançamento MENSAL na categoria 'Ajuste de Saldo' pela diferença.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saldo ajustado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<AjusteSaldoResponseDto> ajustarSaldo(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada,
            @Valid @RequestBody AjusteSaldoRequestDto dto) {
        LocalDate dataRef = allowDateOverride ? dataSimulada : null;
        ResultadoAjusteSaldo resultado = ajustarSaldoUsuarioUseCase.executar(
                new AjustarSaldoCommand(idTelegram, dto.novoSaldoTotal(), dto.motivo(), dataRef)
        );
        return ResponseEntity.ok(AjusteSaldoResponseDto.fromDomain(resultado));
    }
}
