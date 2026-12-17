package ru.yandex.practicum.aggregator.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "spring.kafka")
public record KafkaSettings(
        @NotBlank String bootstrapServers,
        Consumer consumer,
        Producer producer) {

    public record Consumer(
            @NotBlank String groupId,
            @NotBlank String autoOffsetReset,
            boolean enableAutoCommit,
            int maxPollRecords,
            @NotBlank String keyDeserializer,
            @NotBlank String valueDeserializer) {
    }

    public record Producer(
            @NotBlank String keySerializer,
            @NotBlank String valueSerializer,
            @NotBlank String acks
    ) {
    }
}
