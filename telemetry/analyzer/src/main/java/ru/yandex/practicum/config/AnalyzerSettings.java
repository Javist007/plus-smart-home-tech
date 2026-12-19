package ru.yandex.practicum.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Содержит все параметры приложения.
 */
@ConfigurationProperties(prefix = "analyzer")
public record AnalyzerSettings(
        Map<String, String> kafka,
        Source hubs,
        Source snapshots
) {
    public record Source(String topic, String group) {
    }
}
