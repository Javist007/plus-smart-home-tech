package ru.yandex.practicum.telemetry.collector.mapper;

import org.apache.avro.specific.SpecificRecordBase;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.grpc.telemetry.event.*;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;

@Component
public final class HubEventMapper {

    public HubEventAvro toAvro(HubEventProto proto) {
        return HubEventAvro.newBuilder()
                .setHubId(BaseMapper.checkText(proto.getHubId(), "id"))
                .setTimestamp(proto.hasTimestamp() ? BaseMapper.toInstant(proto.getTimestamp()) : Instant.now())
                .setPayload(toPayload(proto))
                .build();
    }

    private static SpecificRecordBase toPayload(HubEventProto proto) {
        return switch (proto.getPayloadCase()) {
            case DEVICE_ADDED -> DeviceAddedEventAvro.newBuilder()
                    .setId(BaseMapper.checkText(proto.getDeviceAdded().getId(), "id"))
                    .setType(DeviceTypeAvro.valueOf(
                            proto.getDeviceAdded().getType().name()))
                    .build();

            case DEVICE_REMOVED -> DeviceRemovedEventAvro.newBuilder()
                    .setId(BaseMapper.checkText(proto.getDeviceRemoved().getId(), "id"))
                    .build();

            case SCENARIO_ADDED -> {
                var added = proto.getScenarioAdded();
                yield ScenarioAddedEventAvro.newBuilder()
                        .setName(BaseMapper.checkText(added.getName(), "name"))
                        .setConditions(
                                added.getConditionList().stream()
                                        .map(HubEventMapper::toCondition)
                                        .toList())
                        .setActions(
                                added.getActionList().stream()
                                        .map(HubEventMapper::toDeviceAction)
                                        .toList())
                        .build();
            }

            case SCENARIO_REMOVED -> ScenarioRemovedEventAvro.newBuilder()
                    .setName(BaseMapper.checkText(proto.getScenarioRemoved().getName(), "name"))
                    .build();

            case PAYLOAD_NOT_SET -> throw new IllegalArgumentException("Неизвестное событие хаба");
        };
    }

    private static ScenarioConditionAvro toCondition(ScenarioConditionProto proto) {
        var builder = ScenarioConditionAvro.newBuilder()
                .setSensorId(BaseMapper.checkText(proto.getSensorId(), "id"))
                .setType(ConditionTypeAvro.valueOf(proto.getType().name()))
                .setOperation(ConditionOperationAvro.valueOf(proto.getOperation().name()));

        switch (proto.getValueCase()) {
            case BOOL_VALUE -> builder.setValue(proto.getBoolValue());
            case INT_VALUE -> builder.setValue(proto.getIntValue());
            default -> {
            }
        }

        return builder.build();
    }

    private static DeviceActionAvro toDeviceAction(DeviceActionProto proto) {
        var builder = DeviceActionAvro.newBuilder()
                .setSensorId(BaseMapper.checkText(proto.getSensorId(), "id"))
                .setType(ActionTypeAvro.valueOf(proto.getType().name()));

        if (proto.hasValue()) {
            builder.setValue(proto.getValue());
        }

        return builder.build();
    }
}