package com.agrilink.order.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handle(RuntimeException ex) {
        HttpStatus status;
        String msg = ex.getMessage() == null ? "Unknown error" : ex.getMessage();
        if (msg.startsWith("Only buyers") || msg.startsWith("Only farmers")
                || msg.startsWith("Insufficient stock")
                || msg.startsWith("Failed to reserve")) {
            status = HttpStatus.BAD_REQUEST;
        } else if (msg.equals("Unauthorized")) {
            status = HttpStatus.FORBIDDEN;
        } else if (msg.equals("Order not found")) {
            status = HttpStatus.NOT_FOUND;
        } else {
            status = HttpStatus.BAD_REQUEST;
        }
        return Mono.just(ResponseEntity.status(status)
                .body(Map.of("error", msg, "timestamp", Instant.now().toString())));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handleValidation(WebExchangeBindException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return Mono.just(ResponseEntity.badRequest()
                .body(Map.of("error", "Validation failed", "details", details)));
    }
}
