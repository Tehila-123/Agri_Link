package com.agrilink.product.exception;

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
        HttpStatus status = switch (ex.getMessage()) {
            case "Unauthorized"        -> HttpStatus.FORBIDDEN;
            case "Product not found"   -> HttpStatus.NOT_FOUND;
            case "Insufficient stock"  -> HttpStatus.CONFLICT;
            default -> ex.getMessage().startsWith("Only farmers") ||
                       ex.getMessage().startsWith("Only buyers")
                       ? HttpStatus.BAD_REQUEST
                       : HttpStatus.BAD_REQUEST;
        };
        return Mono.just(ResponseEntity.status(status)
                .body(Map.of("error", ex.getMessage(), "timestamp", Instant.now().toString())));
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
