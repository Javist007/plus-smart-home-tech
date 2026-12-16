package ru.yandex.practicum.telemetry.collector.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.InvalidTimestampException;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventProducer {

    private final Producer<String, SpecificRecordBase> producer;
    private final KafkaSettings settings;

    public CompletableFuture<Void> sendSensorEvent(SensorEventAvro event) {
        return send(settings.sensorsTopic(), event.getHubId(), event.getTimestamp(), event);
    }

    public CompletableFuture<Void> sendHubEvent(HubEventAvro event) {
        return send(settings.hubsTopic(), event.getHubId(), event.getTimestamp(), event);
    }

    private CompletableFuture<Void> send(String topic, String key, Instant timestamp, SpecificRecordBase event) {
        if (timestamp.isBefore(Instant.EPOCH) || timestamp.isAfter(Instant.MAX)) {
            return CompletableFuture.failedFuture(new InvalidTimestampException("Не корректно указано время"));
        }

        ProducerRecord<String, SpecificRecordBase> record =
                new ProducerRecord<>(topic, null, timestamp.toEpochMilli(), key, event);

        CompletableFuture<Void> completable = new CompletableFuture<>();

        producer.send(record, (metadata, exception) -> {
            if (exception == null) {
                completable.complete(null);
                log.debug("Сообщение отправлено в тему {} раздел {} смещение {} с ключом {}",
                        metadata.topic(), metadata.partition(), metadata.offset(), key);
            } else {
                completable.completeExceptionally(exception);
                log.error("Не удалось отправить сообщение в тему {} с ключом {}", topic, key, exception);
            }
        });
        return completable;
    }
}