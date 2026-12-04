package ru.yandex.practicum.telemetry.collector.service;

import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;

import java.util.concurrent.CompletableFuture;

public interface CollectorService {

    CompletableFuture<Void> publish(SensorEvent event);

    CompletableFuture<Void> publish(HubEvent event);
}