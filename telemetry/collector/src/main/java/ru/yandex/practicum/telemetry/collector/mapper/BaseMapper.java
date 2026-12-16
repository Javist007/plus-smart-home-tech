package ru.yandex.practicum.telemetry.collector.mapper;

import com.google.protobuf.Timestamp;
import lombok.experimental.UtilityClass;

import java.time.Instant;

@UtilityClass
public class BaseMapper {

    public static Instant toInstant(Timestamp timestamp) {
        if (timestamp == null ||
                timestamp.getSeconds() < -62_135_596_800L || timestamp.getSeconds() > 253_402_300_799L ||
                timestamp.getNanos() < 0 || timestamp.getNanos() >= 1_000_000_000) {
            throw new IllegalArgumentException("Время события вне диапазона");
        }
        return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }

    public static String checkText(String value, String field) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("Укажите " + field);
        }
        return value;
    }

}
