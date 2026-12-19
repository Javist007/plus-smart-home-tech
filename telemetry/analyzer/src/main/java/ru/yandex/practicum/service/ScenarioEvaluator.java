package ru.yandex.practicum.service;

import com.google.protobuf.Timestamp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.grpc.telemetry.event.ActionTypeProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;
import ru.yandex.practicum.entity.*;
import ru.yandex.practicum.repository.ScenarioRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScenarioEvaluator {

    private final ScenarioRepository scenarioRepo;
    private final ConditionMatcher matcher;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<DeviceActionRequest> evaluate(SensorsSnapshotAvro snapshot) {
        String hubId = snapshot.getHubId();
        log.debug("Оценка сценариев для хаба {}", hubId);
        List<Scenario> scenarios = scenarioRepo.findByHubId(hubId);
        if (scenarios.isEmpty()) return List.of();

        Timestamp tsProto = Timestamp.newBuilder()
                .setSeconds(snapshot.getTimestamp().getEpochSecond())
                .setNanos(snapshot.getTimestamp().getNano())
                .build();

        List<DeviceActionRequest> result = new ArrayList<>();

        for (Scenario scenario : scenarios) {
            log.debug("Оценка сценария '{}' для концентратора {}", scenario.getName(), hubId);
            boolean matchesAll = true;

            for (ScenarioCondition cond : scenario.getConditions()) {
                String sensorId = cond.getSensor().getId();
                Condition condition = cond.getCondition();

                if (!matcher.matches(snapshot, sensorId,
                        condition.getType(),
                        condition.getOperation(),
                        condition.getValue())) {
                    matchesAll = false;
                    break;
                }
            }

            if (matchesAll) {
                List<ScenarioAction> actionList = new ArrayList<>(scenario.getActions());
                actionList.sort(Comparator.comparing(a -> a.getId().getActionId()));

                for (ScenarioAction act : actionList) {
                    var actionProtoBuilder = DeviceActionProto.newBuilder()
                            .setSensorId(act.getSensor().getId())
                            .setType(ActionTypeProto.valueOf(act.getAction().getType().name()));
                    Integer val = act.getAction().getValue();
                    if (val != null) {
                        actionProtoBuilder.setValue(val);
                    }
                    DeviceActionRequest request = DeviceActionRequest.newBuilder()
                            .setHubId(hubId)
                            .setScenarioName(scenario.getName())
                            .setTimestamp(tsProto)
                            .setAction(actionProtoBuilder.build())
                            .build();
                    result.add(request);
                }

                log.debug("Сгенерированные {} команды для сценария '{}' hub {}", result.size(), scenario.getName(), hubId);
            } else {
                log.debug("Сценарий '{}' для концентратора {} не соответствует", scenario.getName(), hubId);
            }
        }

        return result;
    }
}
