package ru.yandex.practicum.aggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import ru.yandex.practicum.aggregator.config.KafkaSettings;
import ru.yandex.practicum.aggregator.config.TelemetryTopics;


@SpringBootApplication
@EnableConfigurationProperties({KafkaSettings.class, TelemetryTopics.class})
public class AggregatorApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext applicationContext = SpringApplication.run(AggregatorApplication.class, args);

        applicationContext.getBean(AggregationStarter.class).start();
    }
}
