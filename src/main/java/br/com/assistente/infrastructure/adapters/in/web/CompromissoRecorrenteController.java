package br.com.assistente.infrastructure.adapters.in.web;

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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @PatchMapping("/{id}")
    @Operation(summary = "Atualizar compromisso recorrente ou parcelado",
            description = "Atualiza descrição, valor, dia de vencimento e/ou parcelas restantes (apenas para parcelados) sem alterar lançamentos já liquidados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compromisso atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou compromisso já desativado"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário ou compromisso não encontrado")
    })
    public ResponseEntity<CompromissoResponseDto> atualizar(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id,
            @Valid @RequestBody AtualizarCompromissoRequestDto dto) {
        AtualizarCompromissoCommand command = new AtualizarCompromissoCommand(
                idTelegram,
                id,
                dto.descricao(),
                dto.valor(),
                dto.diaVencimento(),
                dto.parcelasRestantes()
        );
        CompromissoRecorrente atualizado = atualizarCompromissoRecorrenteUseCase.executar(command);
        return ResponseEntity.ok(CompromissoResponseDto.fromDomain(atualizado));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desativar compromisso recorrente ou parcelado",
            description = "Desativa o compromisso (soft-delete), removendo-o de provisões e liquidações futuras sem apagar lançamentos já liquidados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compromisso desativado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Compromisso já desativado ou ID inválido"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário ou compromisso não encontrado")
    })
    public ResponseEntity<CompromissoResponseDto> desativar(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        CompromissoRecorrente desativado = desativarCompromissoRecorrenteUseCase.executar(idTelegram, id);
        return ResponseEntity.ok(CompromissoResponseDto.fromDomain(desativado));
    }
}
