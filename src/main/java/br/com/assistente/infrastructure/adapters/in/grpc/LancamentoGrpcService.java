package br.com.assistente.infrastructure.adapters.in.grpc;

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
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AtualizarLancamentoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarLancamentoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.IdRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarLancamentosPorPeriodoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarLancamentosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioResponse;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.util.List;

@GrpcService
public class LancamentoGrpcService extends LancamentoGrpcServiceGrpc.LancamentoGrpcServiceImplBase {

    private final CriarLancamentoUseCase criarLancamentoUseCase;
    private final AtualizarLancamentoUseCase atualizarLancamentoUseCase;
    private final ExcluirLancamentoUseCase excluirLancamentoUseCase;
    private final ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final GrpcIdempotencyService idempotencyService;

    public LancamentoGrpcService(CriarLancamentoUseCase criarLancamentoUseCase,
                                 AtualizarLancamentoUseCase atualizarLancamentoUseCase,
                                 ExcluirLancamentoUseCase excluirLancamentoUseCase,
                                 ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase,
                                 LancamentoRepositoryPort lancamentoRepository,
                                 UsuarioRepositoryPort usuarioRepository,
                                 GrpcIdempotencyService idempotencyService) {
        this.criarLancamentoUseCase = criarLancamentoUseCase;
        this.atualizarLancamentoUseCase = atualizarLancamentoUseCase;
        this.excluirLancamentoUseCase = excluirLancamentoUseCase;
        this.listarLancamentosPorPeriodoUseCase = listarLancamentosPorPeriodoUseCase;
        this.lancamentoRepository = lancamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.idempotencyService = idempotencyService;
    }

    @Override
    public void criarLancamento(CriarLancamentoRequest request, StreamObserver<LancamentoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        String idempotencyKey = GrpcSecurityInterceptor.IDEMPOTENCY_KEY_CTX_KEY.get();

        LancamentoResponse response = idempotencyService.executar(
                idTelegram,
                "CriarLancamento",
                idempotencyKey,
                request,
                LancamentoResponse.parser(),
                () -> {
                    CriarLancamentoCommand command = new CriarLancamentoCommand(
                            idTelegram,
                            GrpcMapper.centavosToBigDecimal(request.getValorCentavos()),
                            GrpcMapper.toDomain(request.getTipoFluxo()),
                            GrpcMapper.toDomain(request.getFrequencia()),
                            request.hasDescricao() ? request.getDescricao() : null,
                            request.hasCategoria() ? request.getCategoria() : null,
                            request.hasIdCompromissoOrigem() ? request.getIdCompromissoOrigem() : null,
                            null
                    );
                    Lancamento salvo = criarLancamentoUseCase.executar(command);
                    return GrpcMapper.toLancamentoResponse(salvo);
                }
        );

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void buscarLancamentoPorId(IdRequest request, StreamObserver<LancamentoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));
        Lancamento lancamento = lancamentoRepository.findById(request.getId())
                .filter(l -> l.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado: " + request.getId()));

        responseObserver.onNext(GrpcMapper.toLancamentoResponse(lancamento));
        responseObserver.onCompleted();
    }

    @Override
    public void listarLancamentosHoje(VazioRequest request, StreamObserver<ListarLancamentosResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        LocalDate hoje = LocalDate.now(FusoHorario.BRASILIA);
        List<LancamentoResponse> itens = lancamentoRepository.listarPorUsuarioEData(usuario.getId(), hoje)
                .stream()
                .map(GrpcMapper::toLancamentoResponse)
                .toList();

        responseObserver.onNext(ListarLancamentosResponse.newBuilder()
                .addAllLancamentos(itens)
                .setTotalCount(itens.size())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void listarLancamentosPorPeriodo(ListarLancamentosPorPeriodoRequest request,
                                            StreamObserver<ListarLancamentosResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        boolean semCategoria = request.hasSemCategoria() && request.getSemCategoria();
        String filtroCategoria = (!semCategoria && request.hasCategoria()) ? request.getCategoria() : null;

        FiltroLancamentosCommand command = new FiltroLancamentosCommand(
                idTelegram,
                request.hasDataInicio() ? GrpcMapper.parseIsoDateOrNull(request.getDataInicio(), "data_inicio") : null,
                request.hasDataFim() ? GrpcMapper.parseIsoDateOrNull(request.getDataFim(), "data_fim") : null,
                request.hasTipoFluxo() ? GrpcMapper.toDomain(request.getTipoFluxo()) : null,
                request.hasFrequencia() ? GrpcMapper.toDomain(request.getFrequencia()) : null,
                filtroCategoria
        );

        List<Lancamento> filtrados = listarLancamentosPorPeriodoUseCase.executar(command);

        if (semCategoria) {
            filtrados = filtrados.stream()
                    .filter(l -> l.getCategoria() == null || l.getCategoria().isBlank())
                    .toList();
        }
        if (request.hasBusca() && !request.getBusca().isBlank()) {
            String termo = NormalizadorTexto.normalizar(request.getBusca());
            filtrados = filtrados.stream()
                    .filter(l -> l.getDescricao() != null
                            && NormalizadorTexto.normalizar(l.getDescricao()).contains(termo))
                    .toList();
        }

        int total = filtrados.size();
        int page = 0;
        int size = total;
        int totalPages = total == 0 ? 0 : 1;

        if (request.hasPage() || request.hasSize()) {
            page = request.hasPage() ? request.getPage() : 0;
            size = request.hasSize() ? request.getSize() : 20;
            if (page < 0 || size <= 0 || size > 100) {
                throw new RegraNegocioException("Parâmetros de paginação inválidos: page deve ser >= 0 e size entre 1 e 100.");
            }
            int fromIndex = Math.min(page * size, total);
            int toIndex = Math.min(fromIndex + size, total);
            totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
            filtrados = filtrados.subList(fromIndex, toIndex);
        }

        List<LancamentoResponse> itens = filtrados.stream()
                .map(GrpcMapper::toLancamentoResponse)
                .toList();

        responseObserver.onNext(ListarLancamentosResponse.newBuilder()
                .addAllLancamentos(itens)
                .setTotalCount(total)
                .setPage(page)
                .setSize(size)
                .setTotalPages(totalPages)
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void atualizarLancamento(AtualizarLancamentoRequest request, StreamObserver<LancamentoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();

        AtualizarLancamentoCommand command = new AtualizarLancamentoCommand(
                idTelegram,
                request.getId(),
                GrpcMapper.centavosToBigDecimal(request.getValorCentavos()),
                GrpcMapper.toDomain(request.getTipoFluxo()),
                GrpcMapper.toDomain(request.getFrequencia()),
                request.hasDescricao() ? request.getDescricao() : null,
                request.hasCategoria() ? request.getCategoria() : null
        );

        Lancamento atualizado = atualizarLancamentoUseCase.executar(command);
        responseObserver.onNext(GrpcMapper.toLancamentoResponse(atualizado));
        responseObserver.onCompleted();
    }

    @Override
    public void excluirLancamento(IdRequest request, StreamObserver<VazioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        excluirLancamentoUseCase.executar(idTelegram, request.getId());
        responseObserver.onNext(VazioResponse.getDefaultInstance());
        responseObserver.onCompleted();
    }
}
