package ru.yandex.practicum.service;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.kafka.telemetry.event.*;

@Service
public class ConditionMatcher {

    public boolean matches(SensorsSnapshotAvro snapshot,
                           String sensorId,
                           ConditionTypeAvro type,
                           ConditionOperationAvro operation,
                           Integer target) {
        var state = snapshot.getSensorsState().get(sensorId);
        if (state == null || target == null) return false;

        Integer reading = switch (state.getData()) {
            case MotionSensorAvro motion when type == ConditionTypeAvro.MOTION -> motion.getMotion() ? 1 : 0;
            case SwitchSensorAvro sw when type == ConditionTypeAvro.SWITCH -> sw.getState() ? 1 : 0;
            case LightSensorAvro light when type == ConditionTypeAvro.LUMINOSITY -> light.getLuminosity();
            case TemperatureSensorAvro temp when type == ConditionTypeAvro.TEMPERATURE -> temp.getTemperatureC();
            case ClimateSensorAvro climate -> switch (type) {
                case TEMPERATURE -> climate.getTemperatureC();
                case CO2LEVEL -> climate.getCo2Level();
                case HUMIDITY -> climate.getHumidity();
                default -> null;
            };
            default -> null;
        };

        if (reading == null) return false;

        return switch (operation) {
            case EQUALS -> reading.equals(target);
            case GREATER_THAN -> reading > target;
            case LOWER_THAN -> reading < target;
        };
    }
}
