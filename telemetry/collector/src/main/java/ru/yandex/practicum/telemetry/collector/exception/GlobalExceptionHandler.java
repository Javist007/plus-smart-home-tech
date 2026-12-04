package ru.yandex.practicum.telemetry.collector.exception;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.KafkaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(KafkaException.class)
    public ProblemDetail handleKafkaFailure(KafkaException exception) {
        log.error("Произошла ошибка Kafka: ", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Не удалось подтвердить запись события в Kafka. Пожалуйста, попробуйте позже.");
    }
}
