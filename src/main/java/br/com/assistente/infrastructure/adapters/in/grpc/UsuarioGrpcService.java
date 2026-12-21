package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase.RegistrarUsuarioCommand;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.RegistrarUsuarioRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ResumoDiarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioGrpcServiceGrpc;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.UsuarioResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.math.BigDecimal;

@GrpcService
public class UsuarioGrpcService extends UsuarioGrpcServiceGrpc.UsuarioGrpcServiceImplBase {

    private final RegistrarUsuarioUseCase registrarUsuarioUseCase;
    private final ObterResumoDiarioUseCase obterResumoDiarioUseCase;

    public UsuarioGrpcService(RegistrarUsuarioUseCase registrarUsuarioUseCase,
                              ObterResumoDiarioUseCase obterResumoDiarioUseCase) {
        this.registrarUsuarioUseCase = registrarUsuarioUseCase;
        this.obterResumoDiarioUseCase = obterResumoDiarioUseCase;
    }

    @Override
    public void registrarUsuario(RegistrarUsuarioRequest request, StreamObserver<UsuarioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        BigDecimal saldoTotal = request.hasSaldoTotalCentavos()
                ? GrpcMapper.centavosToBigDecimal(request.getSaldoTotalCentavos())
                : null;

        Usuario salvo = registrarUsuarioUseCase.executar(
                new RegistrarUsuarioCommand(idTelegram, request.getNome(), saldoTotal)
        );

        responseObserver.onNext(GrpcMapper.toUsuarioResponse(salvo));
        responseObserver.onCompleted();
    }

    @Override
    public void obterResumoDiario(VazioRequest request, StreamObserver<ResumoDiarioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        ResumoDiario resumo = obterResumoDiarioUseCase.executar(idTelegram, null);

        responseObserver.onNext(GrpcMapper.toResumoDiarioResponse(resumo));
        responseObserver.onCompleted();
    }
}
