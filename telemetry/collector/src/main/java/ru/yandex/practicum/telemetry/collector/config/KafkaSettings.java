package ru.yandex.practicum.telemetry.collector.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Конфигурационный класс.
 */
@Validated
@ConfigurationProperties(prefix = "collector.kafka")
public record KafkaSettings(
        @NotBlank String bootstrapServers,
        @NotBlank String sensorsTopic,
        @NotBlank String hubsTopic,
        String clientId,
        String ack,
        boolean enableIdempotence,
        int lingerMs,
        int maxBlockMs,
        int requestTimeoutMs,
        int deliveryTimeoutMs
) {
}
