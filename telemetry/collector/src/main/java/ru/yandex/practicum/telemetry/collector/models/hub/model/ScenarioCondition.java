package ru.yandex.practicum.telemetry.collector.models.hub.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.telemetry.collector.models.hub.enums.ConditionOperator;
import ru.yandex.practicum.telemetry.collector.models.hub.enums.ConditionType;

@Getter
@Setter
@ToString
public class ScenarioCondition {

    @NotBlank
    private String sensorId;
    @NotNull
    private ConditionType type;
    @NotNull
    private ConditionOperator operation;

    private Object value;
}
