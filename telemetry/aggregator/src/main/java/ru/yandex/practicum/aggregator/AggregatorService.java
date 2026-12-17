package ru.yandex.practicum.aggregator;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AggregatorService {

    private final ConcurrentHashMap<String, SensorsSnapshotAvro> snapshots = new ConcurrentHashMap<>();

    public Optional<SensorsSnapshotAvro> updateState(SensorEventAvro event) {
        SensorsSnapshotAvro current = snapshots.get(event.getHubId());

        if (current == null) {
            current = SensorsSnapshotAvro.newBuilder()
                    .setHubId(event.getHubId())
                    .setTimestamp(event.getTimestamp())
                    .setSensorsState(new HashMap<>())
                    .build();
        }

        Map<String, SensorStateAvro> stateMap = current.getSensorsState();
        SensorStateAvro oldState = stateMap.get(event.getId());

        Instant newTs = event.getTimestamp();

        if (oldState != null && oldState.getTimestamp().isAfter(newTs)) {
            return Optional.empty();
        }

        if (oldState != null && Objects.equals(oldState.getData(), event.getPayload())) {
            return Optional.empty();
        }

        Map<String, SensorStateAvro> updatedMap = new HashMap<>(stateMap);
        updatedMap.put(event.getId(),
                SensorStateAvro.newBuilder()
                        .setTimestamp(newTs)
                        .setData(event.getPayload())
                        .build());

        SensorsSnapshotAvro newSnapshot = SensorsSnapshotAvro.newBuilder()
                .setHubId(event.getHubId())
                .setTimestamp(newTs)
                .setSensorsState(updatedMap)
                .build();

        snapshots.put(event.getHubId(), newSnapshot);

        return Optional.of(newSnapshot);
    }
}
