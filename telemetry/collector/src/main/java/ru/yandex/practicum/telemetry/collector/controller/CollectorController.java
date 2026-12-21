package ru.yandex.practicum.telemetry.collector.controller;

import com.google.protobuf.Empty;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.InvalidTimestampException;
import org.apache.kafka.common.errors.SerializationException;
import ru.yandex.practicum.grpc.telemetry.collector.CollectorControllerGrpc;
import ru.yandex.practicum.grpc.telemetry.event.HubEventProto;
import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;
import ru.yandex.practicum.telemetry.collector.service.TelemetryService;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class CollectorController extends CollectorControllerGrpc.CollectorControllerImplBase {

    private final TelemetryService telemetryService;

    @Override
    public void collectSensorEvent(SensorEventProto event, StreamObserver<Empty> response) {
        processRequest(() -> telemetryService.processSensorEvent(event), response);
    }

    @Override
    public void collectHubEvent(HubEventProto event, StreamObserver<Empty> response) {
        processRequest(() -> telemetryService.processHubEvent(event), response);
    }

    private void processRequest(Supplier<CompletableFuture<Void>> action, StreamObserver<Empty> response) {
        try {
            action.get().whenComplete((unused, error) -> {
                if (error != null) {
                    handleError(response, error);
                } else {
                    response.onNext(Empty.getDefaultInstance());
                    response.onCompleted();
                }
            });
        } catch (Exception e) {
            response.onError(mapToGrpcStatus(e));
        }
    }

    private void handleError(StreamObserver<Empty> response, Throwable error) {
        log.warn("Ошибка при публикации события в Kafka", error);
        response.onError(mapToGrpcStatus(error));
    }

    private StatusRuntimeException mapToGrpcStatus(Throwable error) {
        if (error instanceof IllegalArgumentException || error instanceof InvalidTimestampException) {
            return Status.INVALID_ARGUMENT.withDescription(error.getMessage()).asRuntimeException();
        }

        return switch (error) {
            case SerializationException ignored ->
                    Status.INTERNAL.withDescription("Ошибка сериализации данных").asRuntimeException();
            case KafkaException ignored ->
                    Status.UNAVAILABLE.withDescription("Сервис Kafka недоступен").asRuntimeException();
            default -> Status.INTERNAL.withDescription("Внутренняя ошибка сервера").asRuntimeException();
        };
    }
}