package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Lancamento;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase;
import br.com.assistente.domain.ports.in.CriarLancamentoUseCase.CriarLancamentoCommand;
import br.com.assistente.domain.ports.out.LancamentoRepositoryPort;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.FusoHorario;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarLancamentoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.LancamentoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarLancamentosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.util.List;

@GrpcService
public class LancamentoGrpcService extends LancamentoGrpcServiceGrpc.LancamentoGrpcServiceImplBase {

    private final CriarLancamentoUseCase criarLancamentoUseCase;
    private final LancamentoRepositoryPort lancamentoRepository;
    private final UsuarioRepositoryPort usuarioRepository;

    public LancamentoGrpcService(CriarLancamentoUseCase criarLancamentoUseCase,
                                 LancamentoRepositoryPort lancamentoRepository,
                                 UsuarioRepositoryPort usuarioRepository) {
        this.criarLancamentoUseCase = criarLancamentoUseCase;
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
}
