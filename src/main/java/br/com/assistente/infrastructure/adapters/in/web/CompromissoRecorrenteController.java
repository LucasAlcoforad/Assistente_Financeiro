package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.AtualizarCompromissoRecorrenteUseCase.AtualizarCompromissoCommand;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase.CriarCompromissoCommand;
import br.com.assistente.domain.ports.in.DesativarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.infrastructure.adapters.in.web.dto.AtualizarCompromissoRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.CompromissoResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.CriarCompromissoRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/compromissos-recorrentes", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Compromissos Recorrentes", description = "Operações para cadastrar, listar, editar e desativar despesas e receitas fixas ou compras parceladas")
public class CompromissoRecorrenteController {

    private final CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase;
    private final AtualizarCompromissoRecorrenteUseCase atualizarCompromissoRecorrenteUseCase;
    private final DesativarCompromissoRecorrenteUseCase desativarCompromissoRecorrenteUseCase;
    private final CompromissoRepositoryPort compromissoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final boolean allowDateOverride;

    public CompromissoRecorrenteController(CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase,
                                           AtualizarCompromissoRecorrenteUseCase atualizarCompromissoRecorrenteUseCase,
                                           DesativarCompromissoRecorrenteUseCase desativarCompromissoRecorrenteUseCase,
                                           CompromissoRepositoryPort compromissoRepository,
                                           UsuarioRepositoryPort usuarioRepository,
                                           @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.criarCompromissoRecorrenteUseCase = criarCompromissoRecorrenteUseCase;
        this.atualizarCompromissoRecorrenteUseCase = atualizarCompromissoRecorrenteUseCase;
        this.desativarCompromissoRecorrenteUseCase = desativarCompromissoRecorrenteUseCase;
        this.compromissoRepository = compromissoRepository;
        this.usuarioRepository = usuarioRepository;
        this.allowDateOverride = allowDateOverride;
    }

    @PostMapping
    @Operation(summary = "Cadastrar compromisso recorrente ou parcelado",
            description = "Cadastra uma conta fixa ou parcelada. Suporta header opcional Idempotency-Key para evitar duplicidade em retries.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compromisso cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição ou regras de negócio inválidas",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "409", description = "Conflito de Idempotency-Key",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<CompromissoResponseDto> criarCompromisso(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(description = "Chave opcional de idempotência para evitar duplicidade em retries")
            @RequestHeader(value = IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, required = false) String idempotencyKey,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada,
            @Valid @RequestBody CriarCompromissoRequestDto dto) {
        LocalDate dataInicio = allowDateOverride ? dataSimulada : null;
        CriarCompromissoCommand command = new CriarCompromissoCommand(
                idTelegram,
                dto.descricao(),
                dto.categoria(),
                dto.valor(),
                dto.tipoFluxo(),
                dto.tipoRecorrencia(),
                dto.parcelasTotais(),
                dto.diaVencimento(),
                dataInicio
        );

        CompromissoRecorrente salvo = criarCompromissoRecorrenteUseCase.executar(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(CompromissoResponseDto.fromDomain(salvo));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar compromisso recorrente por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compromisso retornado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou compromisso não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<CompromissoResponseDto> buscarPorId(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));
        CompromissoRecorrente compromisso = compromissoRepository.findById(id)
                .filter(c -> c.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compromisso não encontrado: " + id));
        return ResponseEntity.ok(CompromissoResponseDto.fromDomain(compromisso));
    }

    @GetMapping
    @Operation(summary = "Listar compromissos recorrentes",
            description = "Retorna os compromissos do usuário ordenados por dia de vencimento. Por padrão retorna apenas ativos; use ativo=false para inativos ou incluirInativos=true para todos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de compromissos retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<List<CompromissoResponseDto>> listarAtivos(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false, defaultValue = "false") boolean incluirInativos) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        List<CompromissoRecorrente> base;
        if (incluirInativos || Boolean.FALSE.equals(ativo)) {
            base = compromissoRepository.listarTodosPorUsuario(usuario.getId());
            if (ativo != null) {
                boolean filtroAtivo = ativo;
                base = base.stream().filter(c -> c.isAtivo() == filtroAtivo).toList();
            }
        } else {
            base = compromissoRepository.listarAtivosPorUsuario(usuario.getId());
        }

        List<CompromissoResponseDto> compromissos = base.stream()
                .map(CompromissoResponseDto::fromDomain)
                .toList();

        return ResponseEntity.ok(compromissos);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar compromisso recorrente ou parcelado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compromisso atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição ou regras de negócio inválidas",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou compromisso não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<CompromissoResponseDto> atualizar(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id,
            @Valid @RequestBody AtualizarCompromissoRequestDto dto) {
        AtualizarCompromissoCommand command = new AtualizarCompromissoCommand(
                idTelegram,
                id,
                dto.descricao(),
                dto.categoria(),
                dto.valor(),
                dto.tipoFluxo(),
                dto.tipoRecorrencia(),
                dto.parcelasTotais(),
                dto.parcelasRestantes(),
                dto.diaVencimento()
        );
        CompromissoRecorrente atualizado = atualizarCompromissoRecorrenteUseCase.executar(command);
        return ResponseEntity.ok(CompromissoResponseDto.fromDomain(atualizado));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desativar compromisso recorrente ou parcelado")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Compromisso desativado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou compromisso não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<Void> desativar(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        desativarCompromissoRecorrenteUseCase.executar(idTelegram, id);
        return ResponseEntity.noContent().build();
    }
}
