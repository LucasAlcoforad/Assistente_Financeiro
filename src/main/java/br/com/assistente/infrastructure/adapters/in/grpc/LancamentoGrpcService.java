package br.com.assistente.infrastructure.adapters.in.grpc;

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

    public LancamentoGrpcService(CriarLancamentoUseCase criarLancamentoUseCase,
                                 AtualizarLancamentoUseCase atualizarLancamentoUseCase,
                                 ExcluirLancamentoUseCase excluirLancamentoUseCase,
                                 ListarLancamentosPorPeriodoUseCase listarLancamentosPorPeriodoUseCase,
                                 LancamentoRepositoryPort lancamentoRepository,
                                 UsuarioRepositoryPort usuarioRepository) {
        this.criarLancamentoUseCase = criarLancamentoUseCase;
        this.atualizarLancamentoUseCase = atualizarLancamentoUseCase;
        this.excluirLancamentoUseCase = excluirLancamentoUseCase;
        this.listarLancamentosPorPeriodoUseCase = listarLancamentosPorPeriodoUseCase;
        this.lancamentoRepository = lancamentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void criarLancamento(CriarLancamentoRequest request, StreamObserver<LancamentoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();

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
        responseObserver.onNext(GrpcMapper.toLancamentoResponse(salvo));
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

        responseObserver.onNext(ListarLancamentosResponse.newBuilder().addAllLancamentos(itens).build());
        responseObserver.onCompleted();
    }

    @Override
    public void listarLancamentosPorPeriodo(ListarLancamentosPorPeriodoRequest request,
                                            StreamObserver<ListarLancamentosResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();

        FiltroLancamentosCommand command = new FiltroLancamentosCommand(
                idTelegram,
                request.hasDataInicio() ? GrpcMapper.parseIsoDateOrNull(request.getDataInicio(), "data_inicio") : null,
                request.hasDataFim() ? GrpcMapper.parseIsoDateOrNull(request.getDataFim(), "data_fim") : null,
                request.hasTipoFluxo() ? GrpcMapper.toDomain(request.getTipoFluxo()) : null,
                request.hasFrequencia() ? GrpcMapper.toDomain(request.getFrequencia()) : null,
                request.hasCategoria() ? request.getCategoria() : null
        );

        List<LancamentoResponse> itens = listarLancamentosPorPeriodoUseCase.executar(command)
                .stream()
                .map(GrpcMapper::toLancamentoResponse)
                .toList();

        responseObserver.onNext(ListarLancamentosResponse.newBuilder().addAllLancamentos(itens).build());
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
