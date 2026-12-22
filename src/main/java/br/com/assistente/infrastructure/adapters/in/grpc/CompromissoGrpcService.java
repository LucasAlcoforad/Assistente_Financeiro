package br.com.assistente.infrastructure.adapters.in.grpc;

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
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AtualizarCompromissoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CompromissoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.CriarCompromissoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.DesativarCompromissoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarCompromissosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
public class CompromissoGrpcService extends CompromissoGrpcServiceGrpc.CompromissoGrpcServiceImplBase {

    private final CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase;
    private final AtualizarCompromissoRecorrenteUseCase atualizarCompromissoRecorrenteUseCase;
    private final DesativarCompromissoRecorrenteUseCase desativarCompromissoRecorrenteUseCase;
    private final CompromissoRepositoryPort compromissoRepository;
    private final UsuarioRepositoryPort usuarioRepository;

    public CompromissoGrpcService(CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase,
                                  AtualizarCompromissoRecorrenteUseCase atualizarCompromissoRecorrenteUseCase,
                                  DesativarCompromissoRecorrenteUseCase desativarCompromissoRecorrenteUseCase,
                                  CompromissoRepositoryPort compromissoRepository,
                                  UsuarioRepositoryPort usuarioRepository) {
        this.criarCompromissoRecorrenteUseCase = criarCompromissoRecorrenteUseCase;
        this.atualizarCompromissoRecorrenteUseCase = atualizarCompromissoRecorrenteUseCase;
        this.desativarCompromissoRecorrenteUseCase = desativarCompromissoRecorrenteUseCase;
        this.compromissoRepository = compromissoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void criarCompromisso(CriarCompromissoRequest request, StreamObserver<CompromissoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();

        CriarCompromissoCommand command = new CriarCompromissoCommand(
                idTelegram,
                request.getDescricao(),
                GrpcMapper.centavosToBigDecimal(request.getValorCentavos()),
                GrpcMapper.toDomain(request.getTipoFluxo()),
                GrpcMapper.toDomain(request.getTipoRecorrencia()),
                request.hasParcelasTotais() ? request.getParcelasTotais() : null,
                request.hasDiaVencimento() ? request.getDiaVencimento() : null,
                null
        );

        CompromissoRecorrente salvo = criarCompromissoRecorrenteUseCase.executar(command);
        responseObserver.onNext(GrpcMapper.toCompromissoResponse(salvo));
        responseObserver.onCompleted();
    }

    @Override
    public void listarCompromissosAtivos(VazioRequest request, StreamObserver<ListarCompromissosResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        List<CompromissoResponse> itens = compromissoRepository.listarAtivosPorUsuario(usuario.getId())
                .stream()
                .map(GrpcMapper::toCompromissoResponse)
                .toList();

        responseObserver.onNext(ListarCompromissosResponse.newBuilder().addAllCompromissos(itens).build());
        responseObserver.onCompleted();
    }

    @Override
    public void atualizarCompromisso(AtualizarCompromissoRequest request, StreamObserver<CompromissoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        AtualizarCompromissoCommand command = new AtualizarCompromissoCommand(
                idTelegram,
                request.getCompromissoId(),
                request.hasDescricao() ? request.getDescricao() : null,
                request.hasValorCentavos() ? GrpcMapper.centavosToBigDecimal(request.getValorCentavos()) : null,
                request.hasDiaVencimento() ? request.getDiaVencimento() : null,
                request.hasParcelasRestantes() ? request.getParcelasRestantes() : null
        );

        CompromissoRecorrente atualizado = atualizarCompromissoRecorrenteUseCase.executar(command);
        responseObserver.onNext(GrpcMapper.toCompromissoResponse(atualizado));
        responseObserver.onCompleted();
    }

    @Override
    public void desativarCompromisso(DesativarCompromissoRequest request, StreamObserver<CompromissoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        CompromissoRecorrente desativado = desativarCompromissoRecorrenteUseCase.executar(idTelegram, request.getCompromissoId());
        responseObserver.onNext(GrpcMapper.toCompromissoResponse(desativado));
        responseObserver.onCompleted();
    }
}
