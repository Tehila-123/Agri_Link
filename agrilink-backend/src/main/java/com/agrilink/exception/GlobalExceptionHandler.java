package com.agrilink.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handleRuntimeException(RuntimeException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("error", ex.getMessage());
        body.put("timestamp", Instant.now().toString());

        HttpStatus status = switch (ex.getMessage()) {
            case "Unauthorized" -> HttpStatus.FORBIDDEN;
            case "Product not found", "Offer not found", "Order not found",
                 "Notification not found", "Buyer not found", "Farmer not found",
                 "Sender not found", "Receiver not found" -> HttpStatus.NOT_FOUND;
            case "Email already registered" -> HttpStatus.CONFLICT;
            case "Invalid credentials" -> HttpStatus.UNAUTHORIZED;
            default -> HttpStatus.BAD_REQUEST;
        };

        return Mono.just(ResponseEntity.status(status).body(body));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handleValidationException(WebExchangeBindException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining(", "));

        Map<String, Object> body = new HashMap<>();
        body.put("error", "Validation failed");
        body.put("details", errors);
        body.put("timestamp", Instant.now().toString());

        return Mono.just(ResponseEntity.badRequest().body(body));
    }
}
