package com.lentd6190art.fpp.resource.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.security.access.AccessDeniedException;

import jakarta.validation.ConstraintViolationException;

import java.time.Instant;
import java.util.Map;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<Map<String, Object>> handleNotFound(
                        ResourceNotFoundException exception) {
                return buildResponse(HttpStatus.NOT_FOUND, exception.getMessage());
        }

        @ExceptionHandler(ResourceUnavailableException.class)
        public ResponseEntity<Map<String, Object>> handleResourceUnavailable(
                        ResourceUnavailableException exception) {
                return buildResponse(
                                HttpStatus.CONFLICT,
                                exception.getMessage());
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<Map<String, Object>> handleAccessDenied(
                        AccessDeniedException exception) {
                return buildResponse(
                                HttpStatus.FORBIDDEN,
                                exception.getMessage());
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, Object>> handleBadRequest(
                        IllegalArgumentException exception) {
                return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage());
        }

        @ExceptionHandler(JacksonException.class)
        public ResponseEntity<Map<String, Object>> handleJacksonException(
                        JacksonException exception) {
                return buildResponse(
                                HttpStatus.BAD_REQUEST,
                                "Invalid request data");
        }

        @ExceptionHandler({
                        MethodArgumentNotValidException.class,
                        ConstraintViolationException.class,
                        HandlerMethodValidationException.class
        })
        public ResponseEntity<Map<String, Object>> handleValidationException(
                        Exception exception) {
                return buildResponse(
                                HttpStatus.BAD_REQUEST,
                                "Request validation failed");
        }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<Map<String, Object>> handleTypeMismatch(
                        MethodArgumentTypeMismatchException exception) {
                return buildResponse(
                                HttpStatus.BAD_REQUEST,
                                "Invalid value for parameter: " + exception.getName());
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<Map<String, Object>> handleResourceNotFound(
                        NoResourceFoundException exception) {
                return buildResponse(
                                HttpStatus.NOT_FOUND,
                                "The requested endpoint was not found");
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<Map<String, Object>> handleGeneralException(
                        Exception exception) {
                return buildResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "An unexpected error occurred");
        }

        private ResponseEntity<Map<String, Object>> buildResponse(
                        HttpStatus status,
                        String message) {
                Map<String, Object> body = Map.of(
                                "timestamp", Instant.now(),
                                "status", status.value(),
                                "error", status.getReasonPhrase(),
                                "message", message);

                return ResponseEntity.status(status).body(body);
        }
}