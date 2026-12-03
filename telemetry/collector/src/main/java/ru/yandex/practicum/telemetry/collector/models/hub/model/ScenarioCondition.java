package ru.yandex.practicum.telemetry.collector.models.hub.model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.telemetry.collector.models.hub.enums.ConditionOperator;
import ru.yandex.practicum.telemetry.collector.models.hub.enums.ConditionType;

@Getter
@Setter
@ToString
public class ScenarioCondition {
    private String sensorId;
    private ConditionType type;
    private ConditionOperator operation;
    private Object value;
}
