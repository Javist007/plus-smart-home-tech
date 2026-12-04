package ru.yandex.practicum.telemetry.collector.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.telemetry.collector.config.KafkaEventProducer;
import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;
import ru.yandex.practicum.telemetry.collector.service.CollectorService;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectorServiceImpl implements CollectorService {

    private final KafkaEventProducer kafkaProducer;

    @Override
    public CompletableFuture<Void> publish(HubEvent event) {
        return kafkaProducer.sendHubEvent(event);
    }

    @Override
    public CompletableFuture<Void> publish(SensorEvent event) {
        return kafkaProducer.sendSensorEvent(event);
    }
}
