package com.fairqueue.identity.api;

import java.time.Instant;
import jakarta.servlet.http.HttpServletRequest;
import com.fairqueue.identity.application.ApiProblem;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiProblem.class)
    ResponseEntity<ApiError> apiProblem(ApiProblem exception, HttpServletRequest request) {
        return ResponseEntity.status(exception.status()).body(new ApiError(Instant.now(), exception.code(), exception.getMessage(), request.getRequestURI()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException exception, HttpServletRequest request) {
        var message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage()).findFirst().orElse("Request validation failed.");
        return ResponseEntity.badRequest().body(new ApiError(Instant.now(), "validation_failed", message, request.getRequestURI()));
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(new ApiError(Instant.now(), "invalid_request", "Request body is missing or malformed.", request.getRequestURI()));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> dataConflict(DataIntegrityViolationException exception, HttpServletRequest request) {
        return ResponseEntity.status(409).body(new ApiError(Instant.now(), "conflict", "The request conflicts with existing data.", request.getRequestURI()));
    }
    public record ApiError(Instant timestamp, String code, String message, String path) { }
}
