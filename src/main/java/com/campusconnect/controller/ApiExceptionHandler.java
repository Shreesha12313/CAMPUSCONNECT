package com.campusconnect.controller;

import com.campusconnect.dto.ApiDtos;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiDtos.ErrorResponse> invalidBody(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst().map(error -> error.getDefaultMessage()).orElse("Please check the submitted details.");
        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiDtos.ErrorResponse> invalidParameter(ConstraintViolationException exception) {
        return error(HttpStatus.BAD_REQUEST, "One or more request parameters are invalid.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiDtos.ErrorResponse> unreadableBody(HttpMessageNotReadableException exception) {
        return error(HttpStatus.BAD_REQUEST, "Request data is invalid. Check category and status values.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiDtos.ErrorResponse> invalidArgument(IllegalArgumentException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiDtos.ErrorResponse> conflict(DataIntegrityViolationException exception) {
        return error(HttpStatus.CONFLICT, "That record could not be saved because it conflicts with existing data.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiDtos.ErrorResponse> responseStatus(ResponseStatusException exception) {
        return error(HttpStatus.valueOf(exception.getStatusCode().value()), exception.getReason());
    }

    private ResponseEntity<ApiDtos.ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiDtos.ErrorResponse(message, Instant.now()));
    }
}
