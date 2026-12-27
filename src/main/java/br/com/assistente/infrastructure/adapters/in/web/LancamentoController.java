package br.com.assistente.infrastructure.adapters.in.web;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
import br.com.assistente.domain.exception.RegraNegocioException;
import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AtualizarLancamentoUseCase;
import br.com.assistente.domain.ports.in.AtualizarLancamentoUseCase.AtualizarLancamentoCommand;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase.CriarLancamentoCommand;
import br.com.assistente.domain.ports.in.ExcluirLancamentoUseCase;
import br.com.assistente.domain.ports.in.ListarLancamentosPorPeriodoUseCase;
import br.com.assistente.domain.ports.in.ListarLancamentosPorPeriodoUseCase.FiltroLancamentosCommand;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.service.NormalizadorTexto;
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.infrastructure.adapters.in.web.dto.CriarLancamentoRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.ErrorResponseDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.LancamentoResponseDto;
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
import org.springframework.http.HttpHeaders;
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
@RequestMapping(value = "/api/v1/lancamentos", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Lançamentos", description = "Operações para registrar, consultar, editar e excluir despesas e receitas diárias e mensais")
public class LancamentoController {

    private final CriarLancamentoUseCase criarLancamentoUseCase;
    private final AtualizarLancamentoUseCase atualizarLancamentoUseCase;
    private final ExcluirLancamentoUseCase excluirLancamentoUseCase;
    private final ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final boolean allowDateOverride;

    public LancamentoController(CriarLancamentoUseCase criarLancamentoUseCase,
                                AtualizarLancamentoUseCase atualizarLancamentoUseCase,
                                ExcluirLancamentoUseCase excluirLancamentoUseCase,
                                ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase,
                                LancamentoRepositoryPort lancamentoRepository,
                                UsuarioRepositoryPort usuarioRepository,
                                @Value("${assistente.debug.allow-date-override:false}") boolean allowDateOverride) {
        this.criarLancamentoUseCase = criarLancamentoUseCase;
        this.atualizarLancamentoUseCase = atualizarLancamentoUseCase;
        this.excluirLancamentoUseCase = excluirLancamentoUseCase;
        this.listarLancamentosPorPeriodoUseCase = listarLancamentosPorPeriodoUseCase;
        this.lancamentoRepository = lancamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.allowDateOverride = allowDateOverride;
    }

    @PostMapping
    @Operation(summary = "Criar novo lançamento financeiro",
            description = "Registra uma entrada ou saída financeira. Suporta header opcional Idempotency-Key para evitar duplicidade em retries.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Lançamento criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição ou regras de negócio inválidas",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "409", description = "Conflito de Idempotency-Key",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<LancamentoResponseDto> criarLancamento(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(description = "Chave opcional de idempotência para evitar duplicidade em retries")
            @RequestHeader(value = IdempotencyFilter.HEADER_IDEMPOTENCY_KEY, required = false) String idempotencyKey,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada,
            @Valid @RequestBody CriarLancamentoRequestDto dto) {
        LocalDate dataRef = allowDateOverride ? dataSimulada : null;
        CriarLancamentoCommand command = new CriarLancamentoCommand(
                idTelegram,
                dto.valor(),
                dto.tipoFluxo(),
                dto.frequencia(),
                dto.descricao(),
                dto.categoria(),
                dto.idCompromissoOrigem(),
                dataRef
        );

        Lancamento salvo = criarLancamentoUseCase.executar(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(LancamentoResponseDto.fromDomain(salvo));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar lançamento por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lançamento retornado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou lançamento não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<LancamentoResponseDto> buscarPorId(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));
        Lancamento lancamento = lancamentoRepository.findById(id)
                .filter(l -> l.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado: " + id));
        return ResponseEntity.ok(LancamentoResponseDto.fromDomain(lancamento));
    }

    @GetMapping("/hoje")
    @Operation(summary = "Listar lançamentos realizados hoje",
            description = "Retorna todos os lançamentos efetuados na data de hoje pelo usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de lançamentos de hoje retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<List<LancamentoResponseDto>> listarHoje(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(hidden = true) @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        LocalDate hoje = (allowDateOverride && dataSimulada != null)
                ? dataSimulada
                : LocalDate.now(FusoHorario.BRASILIA);
        List<LancamentoResponseDto> lancamentos = lancamentoRepository.listarPorUsuarioEData(usuario.getId(), hoje)
                .stream()
                .map(LancamentoResponseDto::fromDomain)
                .toList();

        return ResponseEntity.ok(lancamentos);
    }

    @GetMapping
    @Operation(summary = "Listar lançamentos por período com filtros opcionais e paginação",
            description = "Permite filtrar por período, fluxo, frequência, categoria (insensível a acentos), texto na descrição (busca), semCategoria=true e paginar via page/size (metadados retornados nos headers X-Total-Count, X-Page, X-Size e X-Total-Pages).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Extrato retornado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de filtro ou paginação inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<List<LancamentoResponseDto>> listarPorPeriodo(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) TipoFluxo tipoFluxo,
            @RequestParam(required = false) Frequencia frequencia,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Boolean semCategoria,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        String filtroCategoria = Boolean.TRUE.equals(semCategoria) ? null : categoria;
        List<Lancamento> filtrados = listarLancamentosPorPeriodoUseCase.executar(
                new FiltroLancamentosCommand(idTelegram, dataInicio, dataFim, tipoFluxo, frequencia, filtroCategoria)
        );

        if (Boolean.TRUE.equals(semCategoria)) {
            filtrados = filtrados.stream()
                    .filter(l -> l.getCategoria() == null || l.getCategoria().isBlank())
                    .toList();
        }
        if (busca != null && !busca.isBlank()) {
            String termo = NormalizadorTexto.normalizar(busca);
            filtrados = filtrados.stream()
                    .filter(l -> l.getDescricao() != null
                            && NormalizadorTexto.normalizar(l.getDescricao()).contains(termo))
                    .toList();
        }

        int total = filtrados.size();
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Total-Count", String.valueOf(total));

        if (page != null || size != null) {
            int p = page != null ? page : 0;
            int s = size != null ? size : 20;
            if (p < 0 || s <= 0 || s > 100) {
                throw new RegraNegocioException("Parâmetros de paginação inválidos: page deve ser >= 0 e size entre 1 e 100.");
            }
            int fromIndex = Math.min(p * s, total);
            int toIndex = Math.min(fromIndex + s, total);
            int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / s);
            headers.add("X-Page", String.valueOf(p));
            headers.add("X-Size", String.valueOf(s));
            headers.add("X-Total-Pages", String.valueOf(totalPages));
            filtrados = filtrados.subList(fromIndex, toIndex);
        }

        List<LancamentoResponseDto> lista = filtrados.stream()
                .map(LancamentoResponseDto::fromDomain)
                .toList();
        return ResponseEntity.ok().headers(headers).body(lista);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar lançamento existente")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lançamento atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou lançamento não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<LancamentoResponseDto> atualizarLancamento(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id,
            @Valid @RequestBody CriarLancamentoRequestDto dto) {
        Lancamento salvo = atualizarLancamentoUseCase.executar(new AtualizarLancamentoCommand(
                idTelegram, id, dto.valor(), dto.tipoFluxo(), dto.frequencia(), dto.descricao(), dto.categoria()
        ));
        return ResponseEntity.ok(LancamentoResponseDto.fromDomain(salvo));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir lançamento existente e reverter impacto no saldo")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Lançamento excluído com sucesso"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou lançamento não encontrado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    public ResponseEntity<Void> excluirLancamento(
            @Parameter(hidden = true) @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        excluirLancamentoUseCase.executar(idTelegram, id);
        return ResponseEntity.noContent().build();
    }
}
