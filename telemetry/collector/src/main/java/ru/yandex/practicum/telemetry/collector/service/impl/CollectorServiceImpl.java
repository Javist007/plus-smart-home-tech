package ru.yandex.practicum.telemetry.collector.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.telemetry.collector.config.KafkaEventProducer;
import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;
import ru.yandex.practicum.telemetry.collector.service.CollectorService;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectorServiceImpl implements CollectorService {

    private final KafkaEventProducer kafkaProducer;

    @Override
    public void publish(HubEvent event) {
        kafkaProducer.sendHubEvent(event);
        log.info("Событие Hub отправлено");
    }

    @Override
    public void publish(SensorEvent event) {
        kafkaProducer.sendSensorEvent(event);
        log.info("Сенсорное событие, отправленное");
    }
}
