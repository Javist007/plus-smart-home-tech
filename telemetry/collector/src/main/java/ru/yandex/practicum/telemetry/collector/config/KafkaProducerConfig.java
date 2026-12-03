package ru.yandex.practicum.telemetry.collector.config;

import lombok.RequiredArgsConstructor;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.yandex.practicum.kafka.serializer.BaseAvroSerializer;

import java.time.Duration;
import java.util.Properties;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(KafkaSettings.class)
public class KafkaProducerConfig {

    @Bean(destroyMethod = "")
    public Producer<String, SpecificRecordBase> kafkaProducer(KafkaSettings settings) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers());
        props.put(ProducerConfig.CLIENT_ID_CONFIG, settings.clientId());
        props.put(ProducerConfig.ACKS_CONFIG, settings.ack());
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, settings.enableIdempotence());
        props.put(ProducerConfig.LINGER_MS_CONFIG, String.valueOf(settings.lingerMs()));
        props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, String.valueOf(settings.maxBlockMs()));
        props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, String.valueOf(settings.requestTimeoutMs()));
        props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, String.valueOf(settings.deliveryTimeoutMs()));
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, BaseAvroSerializer.class.getName());

        return new KafkaProducer<>(props);
    }

    @Bean
    DisposableBean telemetryProducerShutdown(Producer<String, SpecificRecordBase> producer) {
        return () -> {
            try {
                producer.flush();
            } finally {
                producer.close(Duration.ofSeconds(5));
            }
        };
    }
}
