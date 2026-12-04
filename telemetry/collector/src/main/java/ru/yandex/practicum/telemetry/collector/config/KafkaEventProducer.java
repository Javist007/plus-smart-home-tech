package ru.yandex.practicum.telemetry.collector.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.telemetry.collector.mapper.HubMapper;
import ru.yandex.practicum.telemetry.collector.mapper.SensorMapper;
import ru.yandex.practicum.telemetry.collector.models.Event;
import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventProducer {

    private final Producer<String, SpecificRecordBase> producer;
    private final KafkaSettings settings;

    public CompletableFuture<Void> sendSensorEvent(SensorEvent event) {
        return send(settings.sensorsTopic(), event, SensorMapper.toAvro(event));
    }

    public CompletableFuture<Void> sendHubEvent(HubEvent event) {
        return send(settings.hubsTopic(), event, HubMapper.toAvro(event));
    }

    private CompletableFuture<Void> send(String topic, Event event, SpecificRecordBase value) {
        long timestamp = event.getTimestamp().toEpochMilli();
        Long recordTimestamp = timestamp >= 0 ? timestamp : null;

        ProducerRecord<String, SpecificRecordBase> record =
                new ProducerRecord<>(topic, null, recordTimestamp, event.getHubId(), value);

        CompletableFuture<Void> completable = new CompletableFuture<>();

        producer.send(record, (metadata, exception) -> {
            if (exception == null) {
                completable.complete(null);
                log.info("Сообщение отправлено в тему {} раздел {} смещение {} с ключом {}",
                        metadata.topic(), metadata.partition(), metadata.offset(), event.getHubId());
            } else {
                completable.completeExceptionally(exception);
                log.error("Не удалось отправить сообщение в тему {} с ключом {}", topic, event.getHubId(), exception);
            }
        });
        return completable;
    }
}