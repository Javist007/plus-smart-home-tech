package ru.yandex.practicum.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.kafka.telemetry.event.*;
import ru.yandex.practicum.entity.*;
import ru.yandex.practicum.repository.*;

import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class HubService {

    private final SensorRepository sensors;
    private final ScenarioRepository scenarios;
    private final ConditionRepository conditions;
    private final ActionRepository actions;
    private final JdbcTemplate jdbc;

    @Transactional
    public void handle(HubEventAvro event) {
        String hubId = event.getHubId();
        switch (event.getPayload()) {
            case DeviceAddedEventAvro added -> addDevice(hubId, added);
            case DeviceRemovedEventAvro removed -> removeDevice(hubId, removed);
            case ScenarioAddedEventAvro added -> saveScenario(hubId, added);
            case ScenarioRemovedEventAvro removed -> deleteScenario(hubId, removed);
            default -> log.warn("Получено неизвестное событие: {}", event.getPayload().getClass());
        }
    }

    private void addDevice(String hubId, DeviceAddedEventAvro event) {
        if (!sensors.existsByIdAndHubId(event.getId(), hubId)) {
            sensors.save(new Sensor(event.getId(), hubId));
        }
    }

    private void removeDevice(String hubId, DeviceRemovedEventAvro event) {
        if (!sensors.existsByIdAndHubId(event.getId(), hubId)) {
            return;
        }

        var scenarioIds = jdbc.queryForList(
                """
                        select distinct scenario_id from scenario_conditions where sensor_id = ?
                        union
                        select distinct scenario_id from scenario_actions where sensor_id = ?
                        """,
                Long.class,
                event.getId(),
                event.getId()
        );

        if (!scenarioIds.isEmpty()) {
            deleteScenarios(scenarioIds);
        }

        sensors.deleteById(event.getId());
    }

    private void saveScenario(String hubId, ScenarioAddedEventAvro event) {
        var sensorIds = Stream.concat(
                event.getConditions().stream()
                        .map(ScenarioConditionAvro::getSensorId),
                event.getActions().stream()
                        .map(DeviceActionAvro::getSensorId)
        ).collect(Collectors.toSet());

        for (String id : sensorIds) {
            if (!sensors.existsByIdAndHubId(id, hubId)) {
                log.warn("Сценарий {} ссылается на неизвестный датчик {}", event.getName(), id);
                return;
            }
        }

        Scenario scenario = scenarios.findByHubIdAndName(hubId, event.getName())
                .orElseGet(() -> scenarios.save(new Scenario(
                        null, hubId, event.getName(), new HashSet<>(), new HashSet<>())));
        Long sid = scenario.getId();

        deleteScenarioRules(sid);

        for (var cond : event.getConditions()) {
            Integer val = numericValue(cond.getValue());
            Condition c = new Condition(null, cond.getType(), cond.getOperation(), val);
            c = conditions.save(c);
            jdbc.update(
                    """
                            insert into scenario_conditions (scenario_id, sensor_id, condition_id)
                            values (?, ?, ?)
                            """,
                    sid,
                    cond.getSensorId(),
                    c.getId()
            );
        }

        for (var act : event.getActions()) {
            Action a = new Action(null, act.getType(), act.getValue());
            a = actions.save(a);
            jdbc.update(
                    """
                            insert into scenario_actions (scenario_id, sensor_id, action_id)
                            values (?, ?, ?)
                            """,
                    sid,
                    act.getSensorId(),
                    a.getId()
            );
        }
    }

    private void deleteScenario(String hubId, ScenarioRemovedEventAvro event) {
        scenarios.findByHubIdAndName(hubId, event.getName())
                .ifPresent(s -> {
                    Long id = s.getId();
                    deleteScenarioRules(id);
                    scenarios.delete(s);
                });
    }

    private void deleteScenarios(Iterable<Long> ids) {
        for (Long id : ids) {
            deleteScenarioRules(id);
            scenarios.deleteById(id);
        }
    }

    private void deleteScenarioRules(Long scenarioId) {
        jdbc.update("delete from scenario_conditions where scenario_id = ?", scenarioId);
        jdbc.update("delete from scenario_actions where scenario_id = ?", scenarioId);
    }

    private Integer numericValue(Object value) {
        if (value instanceof Boolean b) {
            return b ? 1 : 0;
        }
        return (Integer) value;
    }
}
