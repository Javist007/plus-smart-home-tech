package ru.yandex.practicum.aggregator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.WakeupException;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.aggregator.config.TelemetryTopics;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class AggregationStarter {

    private final Consumer<String, SensorEventAvro> consumer;
    private final Producer<String, SpecificRecordBase> producer;
    private final AggregatorService aggregator;

    private final TelemetryTopics topics;

    private volatile boolean running = true;

    public void start() {
        consumer.subscribe(List.of(topics.sensors()));

        try {
            while (running) {
                ConsumerRecords<String, SensorEventAvro> records =
                        consumer.poll(Duration.ofMillis(1000));

                for (ConsumerRecord<String, SensorEventAvro> rec : records) {
                    processRecord(rec);
                }

                consumer.commitSync();
            }
        } catch (WakeupException exception) {
            log.info("Получено сообщение о пробуждении.");
        } catch (Exception e) {
            log.error("Ошибка при обработке событий датчиков", e);
        } finally {
            try {
                producer.flush();
                consumer.commitSync();
            } finally {
                log.info("Закрываем консьюмер");
                consumer.close();

                log.info("Закрываем");
                producer.close();

                running = false;
            }
        }
    }

    private void processRecord(ConsumerRecord<String, SensorEventAvro> record) {
        aggregator.updateState(record.value())
                .ifPresent(this::sendSnapshot);
    }

    private void sendSnapshot(SensorsSnapshotAvro snapshot) {
        long tsMillis = snapshot.getTimestamp().toEpochMilli();

        ProducerRecord<String, SpecificRecordBase> producerRecord =
                new ProducerRecord<>(topics.snapshots(),
                        null,
                        tsMillis,
                        snapshot.getHubId(),
                        snapshot);

        CompletableFuture<Void> future = new CompletableFuture<>();

        producer.send(producerRecord, (metadata, exception) -> {
            if (exception == null) {
                future.complete(null);
                log.debug("Снапшот {} записан в топик {}", snapshot.getHubId(), metadata.topic());
            } else {
                future.completeExceptionally(exception);
                log.error("Не удалось отправить снапшот", exception);
            }
        });
    }
}

