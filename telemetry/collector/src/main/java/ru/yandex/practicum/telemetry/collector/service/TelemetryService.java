package ru.yandex.practicum.telemetry.collector.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.grpc.telemetry.event.HubEventProto;
import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;
import ru.yandex.practicum.telemetry.collector.config.KafkaEventProducer;
import ru.yandex.practicum.telemetry.collector.mapper.HubEventMapper;
import ru.yandex.practicum.telemetry.collector.mapper.SensorEventMapper;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class TelemetryService {

    private final HubEventMapper hubMapper;
    private final SensorEventMapper sensorMapper;
    private final KafkaEventProducer producer;

    public CompletableFuture<Void> processSensorEvent(SensorEventProto event) {
        return producer.sendSensorEvent(sensorMapper.toAvro(event));
    }

    public CompletableFuture<Void> processHubEvent(HubEventProto event) {
        return producer.sendHubEvent(hubMapper.toAvro(event));
    }
}

