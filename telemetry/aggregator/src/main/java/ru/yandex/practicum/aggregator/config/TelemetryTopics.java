package ru.yandex.practicum.aggregator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telemetry.topics")
public record TelemetryTopics(String sensors, String snapshots) {
}
