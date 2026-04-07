package com.liviubiur.socialservice.infrastructure.web.controller;

import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.InvalidUserProfileException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.infrastructure.web.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ResponseStatus(NOT_FOUND)
    @ExceptionHandler(UserNotFoundException.class)
    public ErrorResponse handleNotFound(UserNotFoundException ex, HttpServletRequest req) {
        return error(NOT_FOUND, ex.getMessage(), req.getRequestURI());
    }

    @ResponseStatus(BAD_REQUEST)
    @ExceptionHandler(InvalidUserProfileException.class)
    public ErrorResponse handleInvalidProfile(InvalidUserProfileException ex, HttpServletRequest request) {
        return error(BAD_REQUEST, ex.getMessage(), request.getRequestURI());
    }

    @ResponseStatus(BAD_REQUEST)
    @ExceptionHandler(IllegalArgumentException.class)
    public ErrorResponse handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        return error(BAD_REQUEST, ex.getMessage(), request.getRequestURI());
    }

    @ResponseStatus(BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ErrorResponse handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return error(BAD_REQUEST, message, request.getRequestURI());
    }

    @ResponseStatus(FORBIDDEN)
    @ExceptionHandler(FraudUserException.class)
    public ErrorResponse handleFraud(FraudUserException ex, HttpServletRequest request) {
        return error(FORBIDDEN, ex.getMessage(), request.getRequestURI());
    }

    @ResponseStatus(CONFLICT)
    @ExceptionHandler(DuplicateKeyException.class)
    public ErrorResponse handleDuplicate(HttpServletRequest request) {
        return error(CONFLICT, "Resource already exists", request.getRequestURI());
    }

    @ResponseStatus(INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public ErrorResponse handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception at {}", request.getRequestURI(), ex);
        return error(INTERNAL_SERVER_ERROR, "An unexpected error occurred", request.getRequestURI());
    }

    private ErrorResponse error(HttpStatus status, String message, String path) {
        return new ErrorResponse(status.value(), status.getReasonPhrase(), message, path);
    }

}
