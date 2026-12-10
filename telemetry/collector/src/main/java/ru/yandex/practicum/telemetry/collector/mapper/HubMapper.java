package ru.yandex.practicum.telemetry.collector.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.yandex.practicum.kafka.telemetry.event.*;
import ru.yandex.practicum.telemetry.collector.models.hub.*;
import ru.yandex.practicum.telemetry.collector.models.hub.model.*;


import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class HubMapper {

    public static HubEventAvro toAvro(HubEvent hubEvent) {
        Object payload = switch (hubEvent) {
            case DeviceAddedEvent e -> toDeviceAdded(e);
            case DeviceRemovedEvent e -> toDeviceRemoved(e);
            case ScenarioAddedEvent e -> toScenarioAdded(e);
            case ScenarioRemovedEvent e -> toScenarioRemoved(e);
            default -> throw new IllegalArgumentException("Неизвестное событие: " + hubEvent.getType());
        };

        return HubEventAvro.newBuilder()
                .setHubId(hubEvent.getHubId())
                .setPayload(payload)
                .setTimestamp(hubEvent.getTimestamp())
                .build();
    }

    private static DeviceAddedEventAvro toDeviceAdded(DeviceAddedEvent event) {
        return DeviceAddedEventAvro.newBuilder()
                .setId(event.getId())
                .setType(DeviceTypeAvro.valueOf(event.getDeviceType().name()))
                .build();
    }

    private static DeviceRemovedEventAvro toDeviceRemoved(DeviceRemovedEvent event) {
        return DeviceRemovedEventAvro.newBuilder()
                .setId(event.getId())
                .build();
    }

    private static ScenarioAddedEventAvro toScenarioAdded(ScenarioAddedEvent event) {
        List<ScenarioConditionAvro> conditions = event.getConditions().stream()
                .map(HubMapper::toScenarioCondition)
                .toList();

        List<DeviceActionAvro> actions = event.getActions().stream()
                .map(HubMapper::toDeviceAction)
                .toList();

        return ScenarioAddedEventAvro.newBuilder()
                .setName(event.getName())
                .setConditions(conditions)
                .setActions(actions)
                .build();
    }

    private static ScenarioRemovedEventAvro toScenarioRemoved(ScenarioRemovedEvent event) {
        return ScenarioRemovedEventAvro.newBuilder()
                .setName(event.getName())
                .build();
    }

    private static ScenarioConditionAvro toScenarioCondition(ScenarioCondition condition) {
        ScenarioConditionAvro.Builder builder = ScenarioConditionAvro.newBuilder()
                .setSensorId(condition.getSensorId())
                .setType(ConditionTypeAvro.valueOf(condition.getType().name()))
                .setOperation(ConditionOperationAvro.valueOf(condition.getOperation().name()));

        if (condition.getValue() != null) {
            builder.setValue(condition.getValue());
        }

        return builder.build();
    }

    private static DeviceActionAvro toDeviceAction(DeviceAction action) {
        DeviceActionAvro.Builder builder = DeviceActionAvro.newBuilder()
                .setSensorId(action.getSensorId())
                .setType(ActionTypeAvro.valueOf(action.getType().name()));

        if (action.getValue() != null) {
            builder.setValue(action.getValue());
        }

        return builder.build();
    }
}
