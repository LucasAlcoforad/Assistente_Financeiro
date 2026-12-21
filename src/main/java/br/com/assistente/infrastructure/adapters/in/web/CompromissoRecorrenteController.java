package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.CompromissoRecorrente;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase;
import br.com.assistente.domain.ports.in.CriarCompromissoRecorrenteUseCase.CriarCompromissoCommand;
import br.com.assistente.domain.ports.out.CompromissoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.infrastructure.adapters.in.web.dto.CompromissoResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.CriarCompromissoRequestDto;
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
import java.util.List;

@RestController
@RequestMapping("/api/v1/compromissos-recorrentes")
@Tag(name = "Compromissos Recorrentes", description = "Operações para cadastrar e listar despesas e receitas fixas ou compras parceladas")
public class CompromissoRecorrenteController {

    private final CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase;
    private final CompromissoRepositoryPort compromissoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final boolean allowDateOverride;

    public CompromissoRecorrenteController(CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase,
                                           CompromissoRepositoryPort compromissoRepository,
                                           UsuarioRepositoryPort usuarioRepository,
                                           @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.criarCompromissoRecorrenteUseCase = criarCompromissoRecorrenteUseCase;
        this.compromissoRepository = compromissoRepository;
        this.usuarioRepository = usuarioRepository;
        this.allowDateOverride = allowDateOverride;
    }

    @PostMapping
    @Operation(summary = "Cadastrar compromisso recorrente ou parcelado",
            description = "Cadastra uma conta fixa ou parcelada. Provisiona até o dia de vencimento e liquida automaticamente do saldo total no dia de vencimento.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compromisso cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição ou regras de negócio inválidas"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<CompromissoResponseDto> criarCompromisso(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(description = "Data simulada (YYYY-MM-DD) para testes em ambiente dev")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada,
            @Valid @RequestBody CriarCompromissoRequestDto dto) {
        LocalDate dataInicio = allowDateOverride ? dataSimulada : null;
        CriarCompromissoCommand command = new CriarCompromissoCommand(
                idTelegram,
                dto.descricao(),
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

    @GetMapping
    @Operation(summary = "Listar compromissos recorrentes ativos",
            description = "Retorna todos os compromissos recorrentes ou parcelados atualmente ativos do usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de compromissos ativos retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<List<CompromissoResponseDto>> listarAtivos(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        List<CompromissoResponseDto> compromissos = compromissoRepository.listarAtivosPorUsuario(usuario.getId())
                .stream()
                .map(CompromissoResponseDto::fromDomain)
                .toList();

        return ResponseEntity.ok(compromissos);
    }
}
