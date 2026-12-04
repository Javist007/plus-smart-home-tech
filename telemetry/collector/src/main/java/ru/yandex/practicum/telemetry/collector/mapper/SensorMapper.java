package ru.yandex.practicum.telemetry.collector.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.yandex.practicum.kafka.telemetry.event.*;
import ru.yandex.practicum.telemetry.collector.models.sensor.SensorEvent;
import ru.yandex.practicum.telemetry.collector.models.sensor.model.*;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class SensorMapper {

    public static SensorEventAvro toAvro(SensorEvent sensorEvent) {
        Object payload = switch (sensorEvent) {
            case ClimateSensorEvent e -> toClimateAvro(e);
            case LightSensorEvent e -> toLightAvro(e);
            case TemperatureSensorEvent e -> toTemperatureAvro(e);
            case SwitchSensorEvent e -> toSwitchAvro(e);
            case MotionSensorEvent e -> toMotionAvro(e);
            default -> throw new IllegalArgumentException("Неизвестное событие: " + sensorEvent.getType());
        };

        return SensorEventAvro.newBuilder()
                .setHubId(sensorEvent.getHubId())
                .setId(sensorEvent.getId())
                .setTimestamp(sensorEvent.getTimestamp())
                .setPayload(payload)
                .build();
    }

    private static ClimateSensorAvro toClimateAvro(ClimateSensorEvent e) {
        return ClimateSensorAvro.newBuilder()
                .setCo2Level(e.getCo2Level())
                .setHumidity(e.getHumidity())
                .setTemperatureC(e.getTemperatureC())
                .build();
    }

    private static LightSensorAvro toLightAvro(LightSensorEvent e) {
        return LightSensorAvro.newBuilder()
                .setLinkQuality(e.getLinkQuality())
                .setLuminosity(e.getLuminosity())
                .build();
    }

    private static MotionSensorAvro toMotionAvro(MotionSensorEvent e) {
        return MotionSensorAvro.newBuilder()
                .setMotion(e.getMotion())
                .setLinkQuality(e.getLinkQuality())
                .setVoltage(e.getVoltage())
                .build();
    }

    private static SwitchSensorAvro toSwitchAvro(SwitchSensorEvent e) {
        return SwitchSensorAvro.newBuilder()
                .setState(e.getState())
                .build();
    }

    private static TemperatureSensorAvro toTemperatureAvro(TemperatureSensorEvent e) {
        return TemperatureSensorAvro.newBuilder()
                .setHubId(e.getHubId())
                .setId(e.getId())
                .setTemperatureC(e.getTemperatureC())
                .setTemperatureF(e.getTemperatureF())
                .setTimestamp(e.getTimestamp())
                .build();
    }
}