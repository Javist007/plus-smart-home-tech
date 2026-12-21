package ru.yandex.practicum.processor;

import io.grpc.StatusRuntimeException;
import io.grpc.Status.Code;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.config.AnalyzerSettings;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.grpc.telemetry.hubrouter.HubRouterControllerGrpc.HubRouterControllerBlockingStub;
import ru.yandex.practicum.kafka.deserializer.HubEventDeserializer;
import ru.yandex.practicum.kafka.deserializer.SensorsSnapshotDeserializer;
import ru.yandex.practicum.kafka.telemetry.event.*;
import ru.yandex.practicum.service.HubService;
import ru.yandex.practicum.service.ScenarioEvaluator;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class AnalyzerRunner implements ApplicationRunner {

    private static final long POLL_TIMEOUT_MS = 300;
    private static final int GRPC_DEADLINE_SEC = 5;
    private static final long INITIAL_BACKOFF_MS = 1_000;
    private static final long MAX_BACKOFF_MS = 60_000;

    private final AnalyzerSettings settings;
    private final HubService hubService;
    private final ScenarioEvaluator evaluator;

    @GrpcClient("hub-router")
    private final HubRouterControllerBlockingStub router;

    public AnalyzerRunner(AnalyzerSettings settings,
                          HubService hubService,
                          ScenarioEvaluator evaluator,
                          @GrpcClient("hub-router") HubRouterControllerBlockingStub router) {
        this.settings = settings;
        this.hubService = hubService;
        this.evaluator = evaluator;
        this.router = router;
    }

    /**
     * Флаги для корректного завершения работы.
     */
    private volatile boolean stopping = false;
    private volatile RuntimeException failure = null;

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        Thread hubThread = new Thread(this::consumeHubEvents, "hub-events");
        Thread snapThread = new Thread(this::consumeSnapshots, "snapshots");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            stopping = true;
            try {
                hubThread.join();
                snapThread.join();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }));

        hubThread.start();
        snapThread.start();

        hubThread.join();
        snapThread.join();

        if (failure != null) {
            throw failure;
        }
    }

    private void consumeHubEvents() {
        try (KafkaConsumer<String, HubEventAvro> consumer = createHubConsumer()) {
            consumer.subscribe(List.of(settings.hubs().topic()));
            while (!stopping) {
                ConsumerRecords<String, HubEventAvro> recs = consumer.poll(Duration.ofMillis(POLL_TIMEOUT_MS));
                for (ConsumerRecord<String, HubEventAvro> r : recs) {
                    if (stopping) break;
                    hubService.handle(r.value());
                    consumer.commitSync(Map.of(
                            new TopicPartition(r.topic(), r.partition()),
                            new OffsetAndMetadata(r.offset() + 1)
                    ));
                }
            }
        } catch (RuntimeException exception) {
            failure = exception;
            stopping = true;
        }
    }

    private void consumeSnapshots() {
        try (KafkaConsumer<String, SensorsSnapshotAvro> consumer = createSnapshotConsumer()) {
            consumer.subscribe(List.of(settings.snapshots().topic()));

            while (!stopping) {
                ConsumerRecords<String, SensorsSnapshotAvro> records =
                        consumer.poll(Duration.ofMillis(POLL_TIMEOUT_MS));

                if (records.isEmpty()) continue;

                Map<TopicPartition, OffsetAndMetadata> pendingOffsets = new HashMap<>();

                for (ConsumerRecord<String, SensorsSnapshotAvro> record : records) {
                    if (stopping) break;

                    boolean ok = processSnapshot(record);
                    if (ok) {
                        pendingOffsets.put(
                                new TopicPartition(record.topic(), record.partition()),
                                new OffsetAndMetadata(record.offset() + 1));
                    }
                }

                if (!pendingOffsets.isEmpty()) {
                    consumer.commitAsync(pendingOffsets, (offsets, exception) -> {
                        if (exception != null) {
                            log.warn("Не удалось зафиксировать offset после обработки снимков", exception);
                        } else {
                            log.debug("Отправлены offsets: {}", offsets);
                        }
                    });
                }
            }
        } catch (RuntimeException exception) {
            failure = exception;
            stopping = true;
            log.error("Непредвиденная ошибка при чтении снимков", exception);
        }
    }

    @SuppressWarnings("BusyWait, ResultOfMethodCallIgnored")
    private void sendCommand(DeviceActionRequest request) {
        long delayMs = INITIAL_BACKOFF_MS;
        while (!stopping) {
            try {
                router.withDeadlineAfter(GRPC_DEADLINE_SEC, TimeUnit.SECONDS).handleDeviceAction(request);
                return;
            } catch (StatusRuntimeException exception) {
                if (exception.getStatus().getCode() == Code.UNAVAILABLE) {
                    log.warn("Hub Router недоступен: {}. Повторяем через {} ms", exception.getMessage(), delayMs);
                } else {
                    log.error("Не удалось отправить команду: {}", exception.getMessage(), exception);
                    throw exception;
                }
            } catch (RuntimeException e) {
                log.error("Непредвиденная ошибка при отправке команды: {}", e.getMessage(), e);
            }

            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interruptedException);
            }
            delayMs = Math.min(delayMs * 2, MAX_BACKOFF_MS);
        }
    }

    private Map<String, Object> commonProps(String groupId) {
        var props = new HashMap<String, Object>(settings.kafka());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, Boolean.FALSE);
        return props;
    }

    private KafkaConsumer<String, HubEventAvro> createHubConsumer() {
        return new KafkaConsumer<>(
                commonProps(settings.hubs().group()),
                new StringDeserializer(),
                new HubEventDeserializer()
        );
    }

    private KafkaConsumer<String, SensorsSnapshotAvro> createSnapshotConsumer() {
        return new KafkaConsumer<>(
                commonProps(settings.snapshots().group()),
                new StringDeserializer(),
                new SensorsSnapshotDeserializer()
        );
    }

    private boolean processSnapshot(ConsumerRecord<String, SensorsSnapshotAvro> record) {
        try {
            List<DeviceActionRequest> cmds = evaluator.evaluate(record.value());
            for (DeviceActionRequest cmd : cmds) {
                sendCommand(cmd);
            }
            return true;
        } catch (Exception exception) {
            log.error("Ошибка при обработке снимка {} из топика {}", record.key(), record.topic(), exception);
            return false;
        }
    }
}
