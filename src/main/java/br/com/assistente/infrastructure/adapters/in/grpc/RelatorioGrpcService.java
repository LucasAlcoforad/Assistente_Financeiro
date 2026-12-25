package br.com.assistente.infrastructure.adapters.in.grpc;

import br.com.assistente.domain.ports.in.ObterAnalisePeriodoUseCase;
import br.com.assistente.domain.vo.AnalisePeriodo;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AnalisePeriodoRequest;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.AnalisePeriodoResponse;
import br.com.assistente.infrastructure.adapters.in.grpc.proto.RelatorioGrpcServiceGrpc;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.LocalDate;

@GrpcService
public class RelatorioGrpcService extends RelatorioGrpcServiceGrpc.RelatorioGrpcServiceImplBase {

    private final ObterAnalisePeriodoUseCase obterAnalisePeriodoUseCase;

    public RelatorioGrpcService(ObterAnalisePeriodoUseCase obterAnalisePeriodoUseCase) {
        this.obterAnalisePeriodoUseCase = obterAnalisePeriodoUseCase;
    }

    @Override
    public void obterAnalisePeriodo(AnalisePeriodoRequest request, StreamObserver<AnalisePeriodoResponse> responseObserver) {
        Long idTelegram = GrpcSecurityInterceptor.TELEGRAM_ID_CTX_KEY.get();
        LocalDate inicio = request.hasDataInicio() ? GrpcMapper.parseIsoDateOrNull(request.getDataInicio(), "data_inicio") : null;
        LocalDate fim = request.hasDataFim() ? GrpcMapper.parseIsoDateOrNull(request.getDataFim(), "data_fim") : null;

        AnalisePeriodo analise = obterAnalisePeriodoUseCase.executar(idTelegram, inicio, fim, null);
        responseObserver.onNext(GrpcMapper.toAnalisePeriodoResponse(analise));
        responseObserver.onCompleted();
    }
}
