package br.com.assistente.infrastructure.adapters.in.web;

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
import br.com.assistente.domain.vo.Frequencia;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.domain.vo.TipoFluxo;
import br.com.assistente.infrastructure.adapters.in.web.dto.CriarLancamentoRequestDto;
import br.com.assistente.infrastructure.adapters.in.web.dto.LancamentoResponseDto;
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
@RequestMapping("/api/v1/lancamentos")
@Tag(name = "Lançamentos", description = "Operações para registrar e consultar despesas e receitas diárias e mensais")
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
            description = "Registra uma entrada ou saída financeira. DIARIO afeta 100% da cota de hoje e saldo total; MENSAL afeta saldo total e recalcula a cota diária.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Lançamento criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da requisição ou regras de negócio inválidas"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<LancamentoResponseDto> criarLancamento(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @Parameter(description = "Data simulada (YYYY-MM-DD) para testar virada de dia/mês em ambiente dev")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada,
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

    @GetMapping("/hoje")
    @Operation(summary = "Listar lançamentos realizados hoje",
            description = "Retorna todos os lançamentos efetuados na data de hoje pelo usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de lançamentos de hoje retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-Telegram-Id ausente ou inválido"),
            @ApiResponse(responseCode = "401", description = "Token de serviço inválido ou não fornecido"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<List<LancamentoResponseDto>> listarHoje(
            @Parameter(description = "ID único do usuário no Telegram", required = true)
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataSimulada) {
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
    @Operation(summary = "Listar lançamentos por período com filtros opcionais")
    public ResponseEntity<List<LancamentoResponseDto>> listarPorPeriodo(
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) TipoFluxo tipoFluxo,
            @RequestParam(required = false) Frequencia frequencia,
            @RequestParam(required = false) String categoria) {
        List<LancamentoResponseDto> lista = listarLancamentosPorPeriodoUseCase.executar(
                        new FiltroLancamentosCommand(idTelegram, dataInicio, dataFim, tipoFluxo, frequencia, categoria)
                )
                .stream()
                .map(LancamentoResponseDto::fromDomain)
                .toList();
        return ResponseEntity.ok(lista);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar lançamento existente")
    public ResponseEntity<LancamentoResponseDto> atualizarLancamento(
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id,
            @Valid @RequestBody CriarLancamentoRequestDto dto) {
        Lancamento salvo = atualizarLancamentoUseCase.executar(new AtualizarLancamentoCommand(
                idTelegram, id, dto.valor(), dto.tipoFluxo(), dto.frequencia(), dto.descricao(), dto.categoria()
        ));
        return ResponseEntity.ok(LancamentoResponseDto.fromDomain(salvo));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir lançamento existente e reverter impacto no saldo")
    public ResponseEntity<Void> excluirLancamento(
            @RequestHeader("X-Telegram-Id") Long idTelegram,
            @PathVariable Long id) {
        excluirLancamentoUseCase.executar(idTelegram, id);
        return ResponseEntity.noContent().build();
    }
}
