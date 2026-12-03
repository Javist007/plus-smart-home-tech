package ru.yandex.practicum.telemetry.collector.service;

import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;

public interface CollectorService {

    void publish(SensorEvent event);

    void publish(HubEvent event);
}