package ru.yandex.practicum.telemetry.collector.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.telemetry.collector.models.hub.HubEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;
import ru.yandex.practicum.telemetry.collector.service.CollectorService;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
@Slf4j
public class CollectorController {
    private final CollectorService collectorService;

    @PostMapping("/sensors")
    public CompletableFuture<Void> collectSensorsEvent(@Valid @RequestBody SensorEvent sensorEvent) {
        log.info("CollectorController publish sensorEvent={}", sensorEvent);
        return collectorService.publish(sensorEvent);
    }

    @PostMapping("/hubs")
    public CompletableFuture<Void> collectHubsEvent(@Valid @RequestBody HubEvent hubEvent) {
        log.info("CollectorController publish hubEvent={}", hubEvent);
        return collectorService.publish(hubEvent);
    }
}
