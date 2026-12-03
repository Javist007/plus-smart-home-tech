package ru.yandex.practicum.telemetry.collector.models;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public abstract class Event {

    @NotBlank
    private String hubId;

    @JsonSetter(nulls = Nulls.FAIL)
    private Instant timestamp = Instant.now();
}
