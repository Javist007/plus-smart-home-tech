package ru.yandex.practicum.telemetry.collector.mapper;

import org.apache.avro.specific.SpecificRecordBase;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.grpc.telemetry.event.*;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;

@Component
public final class SensorEventMapper {

    public SensorEventAvro toAvro(SensorEventProto proto) {
        return SensorEventAvro.newBuilder()
                .setId(BaseMapper.checkText(proto.getId(), "id"))
                .setHubId(BaseMapper.checkText(proto.getHubId(), "hubId"))
                .setTimestamp(proto.hasTimestamp() ? BaseMapper.toInstant(proto.getTimestamp()) : Instant.now())
                .setPayload(toPayload(proto))
                .build();
    }

    private static SpecificRecordBase toPayload(SensorEventProto proto) {
        return switch (proto.getPayloadCase()) {
            case MOTION_SENSOR -> MotionSensorAvro.newBuilder()
                    .setLinkQuality(proto.getMotionSensor().getLinkQuality())
                    .setMotion(proto.getMotionSensor().getMotion())
                    .setVoltage(proto.getMotionSensor().getVoltage())
                    .build();

            case TEMPERATURE_SENSOR -> TemperatureSensorAvro.newBuilder()
                    .setTemperatureC(proto.getTemperatureSensor().getTemperatureC())
                    .setTemperatureF(proto.getTemperatureSensor().getTemperatureF())
                    .build();

            case LIGHT_SENSOR -> LightSensorAvro.newBuilder()
                    .setLinkQuality(proto.getLightSensor().getLinkQuality())
                    .setLuminosity(proto.getLightSensor().getLuminosity())
                    .build();

            case CLIMATE_SENSOR -> ClimateSensorAvro.newBuilder()
                    .setTemperatureC(proto.getClimateSensor().getTemperatureC())
                    .setHumidity(proto.getClimateSensor().getHumidity())
                    .setCo2Level(proto.getClimateSensor().getCo2Level())
                    .build();

            case SWITCH_SENSOR -> SwitchSensorAvro.newBuilder()
                    .setState(proto.getSwitchSensor().getState())
                    .build();

            default -> throw new IllegalArgumentException(
                    "Неподдерживаемая полезная нагрузка датчика: " + proto.getPayloadCase());
        };
    }
}
