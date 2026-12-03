package ru.yandex.practicum.telemetry.collector.models.hub;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.telemetry.collector.models.Event;
import ru.yandex.practicum.telemetry.collector.models.hub.enums.HubEventType;
import ru.yandex.practicum.telemetry.collector.models.hub.model.DeviceAddedEvent;
import ru.yandex.practicum.telemetry.collector.models.hub.model.DeviceRemovedEvent;
import ru.yandex.practicum.telemetry.collector.models.hub.model.ScenarioAddedEvent;
import ru.yandex.practicum.telemetry.collector.models.hub.model.ScenarioRemovedEvent;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DeviceAddedEvent.class, name = "DEVICE_ADDED"),
        @JsonSubTypes.Type(value = DeviceRemovedEvent.class, name = "DEVICE_REMOVED"),
        @JsonSubTypes.Type(value = ScenarioAddedEvent.class, name = "SCENARIO_ADDED"),
        @JsonSubTypes.Type(value = ScenarioRemovedEvent.class, name = "SCENARIO_REMOVED")
})
@Getter
@Setter
@ToString
public abstract class HubEvent extends Event {

    @NotNull
    public abstract HubEventType getType();
}
