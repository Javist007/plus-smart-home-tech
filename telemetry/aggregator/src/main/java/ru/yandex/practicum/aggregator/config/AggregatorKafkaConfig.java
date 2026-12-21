package ru.yandex.practicum.aggregator.config;

import lombok.RequiredArgsConstructor;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

import java.util.Map;


@Configuration
@RequiredArgsConstructor
public class AggregatorKafkaConfig {

    private final KafkaSettings settings;

    @Bean
    public KafkaConsumer<String, SensorEventAvro> sensorConsumer() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, settings.consumer().groupId(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, settings.consumer().autoOffsetReset(),
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, settings.consumer().enableAutoCommit(),
                ConsumerConfig.MAX_POLL_RECORDS_CONFIG, String.valueOf(settings.consumer().maxPollRecords()),
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, settings.consumer().keyDeserializer(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, settings.consumer().valueDeserializer()
        ));
    }

    @Bean
    public KafkaProducer<String, SpecificRecordBase> snapshotProducer() {
        return new KafkaProducer<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers(),
                ProducerConfig.ACKS_CONFIG, settings.producer().acks(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, settings.producer().keySerializer(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, settings.producer().valueSerializer()
        ));
    }
}
