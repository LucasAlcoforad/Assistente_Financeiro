package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.exception.UsuarioNaoEncontradoException;
import br.com.assistente.domain.model.Usuario;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.AjustarSaldoCommand;
import br.com.assistente.domain.ports.in.AjustarSaldoUsuarioUseCase.ResultadoAjusteSaldo;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase;
import br.com.assistente.domain.ports.in.AtualizarPerfilUsuarioUseCase.AtualizarPerfilCommand;
import br.com.assistente.domain.ports.in.ObterResumoDiarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase;
import br.com.assistente.domain.ports.in.RegistrarUsuarioUseCase.RegistrarUsuarioCommand;
import br.com.assistente.domain.ports.out.UsuarioRepositoryPort;
import br.com.assistente.domain.vo.ResumoDiario;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AjustarSaldoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AjusteSaldoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AtualizarPerfilRequest;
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
    private final AtualizarPerfilUsuarioUseCase atualizarPerfilUsuarioUseCase;
    private final AjustarSaldoUsuarioUseCase ajustarSaldoUsuarioUseCase;
    private final ObterResumoDiarioUseCase obterResumoDiarioUseCase;
    private final UsuarioRepositoryPort usuarioRepository;

    public UsuarioGrpcService(RegistrarUsuarioUseCase registrarUsuarioUseCase,
                              AtualizarPerfilUsuarioUseCase atualizarPerfilUsuarioUseCase,
                              AjustarSaldoUsuarioUseCase ajustarSaldoUsuarioUseCase,
                              ObterResumoDiarioUseCase obterResumoDiarioUseCase,
                              UsuarioRepositoryPort usuarioRepository) {
        this.registrarUsuarioUseCase = registrarUsuarioUseCase;
        this.atualizarPerfilUsuarioUseCase = atualizarPerfilUsuarioUseCase;
        this.ajustarSaldoUsuarioUseCase = ajustarSaldoUsuarioUseCase;
        this.obterResumoDiarioUseCase = obterResumoDiarioUseCase;
        this.usuarioRepository = usuarioRepository;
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
    public void obterUsuario(VazioRequest request, StreamObserver<UsuarioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        responseObserver.onNext(GrpcMapper.toUsuarioResponse(usuario));
        responseObserver.onCompleted();
    }

    @Override
    public void atualizarPerfil(AtualizarPerfilRequest request, StreamObserver<UsuarioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario salvo = atualizarPerfilUsuarioUseCase.executar(
                new AtualizarPerfilCommand(idTelegram, request.getNome())
        );

        responseObserver.onNext(GrpcMapper.toUsuarioResponse(salvo));
        responseObserver.onCompleted();
    }

    @Override
    public void ajustarSaldo(AjustarSaldoRequest request, StreamObserver<AjusteSaldoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        BigDecimal novoSaldo = GrpcMapper.centavosToBigDecimal(request.getNovoSaldoTotalCentavos());
        String motivo = request.hasMotivo() ? request.getMotivo() : null;

        ResultadoAjusteSaldo resultado = ajustarSaldoUsuarioUseCase.executar(
                new AjustarSaldoCommand(idTelegram, novoSaldo, motivo)
        );

        AjusteSaldoResponse.Builder builder = AjusteSaldoResponse.newBuilder()
                .setUsuario(GrpcMapper.toUsuarioResponse(resultado.usuario()));
        if (resultado.lancamentoAjuste() != null) {
            builder.setLancamentoAjuste(GrpcMapper.toLancamentoResponse(resultado.lancamentoAjuste()));
        }

        responseObserver.onNext(builder.build());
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
