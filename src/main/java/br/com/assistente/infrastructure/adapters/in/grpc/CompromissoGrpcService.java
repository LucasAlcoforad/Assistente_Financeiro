package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.exception.RecursoNaoEncontradoException;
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
import br.com.assistente.infrastructure.adapters.in.grpc.proto.IdRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarCompromissosRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.ListarCompromissosResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.VazioResponse;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
public class CompromissoGrpcService extends CompromissoGrpcServiceGrpc.CompromissoGrpcServiceImplBase {

    private final CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase;
    private final AtualizarCompromissoRecorrenteUseCase atualizarCompromissoUseCase;
    private final DesativarCompromissoRecorrenteUseCase desativarCompromissoUseCase;
    private final CompromissoRepositoryPort compromissoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final GrpcIdempotencyService idempotencyService;

    public CompromissoGrpcService(CriarCompromissoRecorrenteUseCase criarCompromissoRecorrenteUseCase,
                                  AtualizarCompromissoRecorrenteUseCase atualizarCompromissoUseCase,
                                  DesativarCompromissoRecorrenteUseCase desativarCompromissoUseCase,
                                  CompromissoRepositoryPort compromissoRepository,
                                  UsuarioRepositoryPort usuarioRepository,
                                  GrpcIdempotencyService idempotencyService) {
        this.criarCompromissoRecorrenteUseCase = criarCompromissoRecorrenteUseCase;
        this.atualizarCompromissoUseCase = atualizarCompromissoUseCase;
        this.desativarCompromissoUseCase = desativarCompromissoUseCase;
        this.compromissoRepository = compromissoRepository;
        this.usuarioRepository = usuarioRepository;
        this.idempotencyService = idempotencyService;
    }

    @Override
    public void criarCompromisso(CriarCompromissoRequest request, StreamObserver<CompromissoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        String idempotencyKey = GrpcSecurityInterceptor.IDEMPOTENCY_KEY_CTX_KEY.get();

        CompromissoResponse response = idempotencyService.executar(
                idTelegram,
                "CriarCompromisso",
                idempotencyKey,
                request,
                CompromissoResponse.parser(),
                () -> {
                    CriarCompromissoCommand command = new CriarCompromissoCommand(
                            idTelegram,
                            request.getDescricao(),
                            request.hasCategoria() ? request.getCategoria() : null,
                            GrpcMapper.centavosToBigDecimal(request.getValorCentavos()),
                            GrpcMapper.toDomain(request.getTipoFluxo()),
                            GrpcMapper.toDomain(request.getTipoRecorrencia()),
                            request.hasParcelasTotais() ? request.getParcelasTotais() : null,
                            request.hasDiaVencimento() ? request.getDiaVencimento() : null,
                            null
                    );
                    CompromissoRecorrente salvo = criarCompromissoRecorrenteUseCase.executar(command);
                    return GrpcMapper.toCompromissoResponse(salvo);
                }
        );

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void buscarCompromissoPorId(IdRequest request, StreamObserver<CompromissoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));
        CompromissoRecorrente compromisso = compromissoRepository.findById(request.getId())
                .filter(c -> c.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compromisso não encontrado: " + request.getId()));

        responseObserver.onNext(GrpcMapper.toCompromissoResponse(compromisso));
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
    public void listarCompromissos(ListarCompromissosRequest request, StreamObserver<ListarCompromissosResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        Usuario usuario = usuarioRepository.findByIdTelegram(idTelegram)
                .orElseThrow(() -> new UsuarioNaoEncontradoException(idTelegram));

        Boolean ativo = request.hasAtivo() ? request.getAtivo() : null;
        boolean incluirInativos = request.getIncluirInativos();

        List<CompromissoRecorrente> base;
        if (incluirInativos || Boolean.FALSE.equals(ativo)) {
            base = compromissoRepository.listarTodosPorUsuario(usuario.getId());
            if (ativo != null) {
                boolean filtroAtivo = ativo;
                base = base.stream().filter(c -> c.isAtivo() == filtroAtivo).toList();
            }
        } else {
            base = compromissoRepository.listarAtivosPorUsuario(usuario.getId());
        }

        List<CompromissoResponse> itens = base.stream()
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
                request.getId(),
                request.getDescricao(),
                request.hasCategoria() ? request.getCategoria() : null,
                GrpcMapper.centavosToBigDecimal(request.getValorCentavos()),
                GrpcMapper.toDomain(request.getTipoFluxo()),
                GrpcMapper.toDomain(request.getTipoRecorrencia()),
                request.hasParcelasTotais() ? request.getParcelasTotais() : null,
                request.hasParcelasRestantes() ? request.getParcelasRestantes() : null,
                request.hasDiaVencimento() ? request.getDiaVencimento() : null
        );

        CompromissoRecorrente salvo = atualizarCompromissoUseCase.executar(command);
        responseObserver.onNext(GrpcMapper.toCompromissoResponse(salvo));
        responseObserver.onCompleted();
    }

    @Override
    public void desativarCompromisso(IdRequest request, StreamObserver<VazioResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        desativarCompromissoUseCase.executar(idTelegram, request.getId());
        responseObserver.onNext(VazioResponse.getDefaultInstance());
        responseObserver.onCompleted();
    }
}
