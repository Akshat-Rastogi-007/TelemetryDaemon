package com.telemtry.telemetryserver.common.exception;

import com.telemtry.telemetryserver.common.domain.ApiResponseDto;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Map<String, String> EMPTY_MAP = Collections.emptyMap();


    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponseDto<?>> resourceNotFoundException(ResourceNotFoundException e) {
        return buildResponse(HttpStatus.NOT_FOUND, e.getMessage());
    }


    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<ApiResponseDto<?>> resourceAlreadyExistsException(ResourceAlreadyExistsException e) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage());
    }


    @ExceptionHandler({TokenInvalidException.class, UnauthenticatedException.class, AgentExceptionError.class})
    public ResponseEntity<ApiResponseDto<?>> unauthenticatedException(RuntimeException e) {
        return buildResponse(HttpStatus.UNAUTHORIZED, e.getMessage());
    }


    @ExceptionHandler(AgentCredentialGenerationException.class)
    public ResponseEntity<ApiResponseDto<?>> agentCredentialGenerationException(AgentCredentialGenerationException e) {
        logger.error("Agent credential generation failed.", e);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to generate agent credentials.");
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponseDto<?>> validationException(MethodArgumentNotValidException e) {

        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                message.isBlank() ? "Invalid request payload." : message
        );
    }


    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponseDto<?>> constraintViolationException(ConstraintViolationException e) {
        return buildResponse(HttpStatus.BAD_REQUEST, e.getMessage());
    }


    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiResponseDto<?>> notFound(NoHandlerFoundException e) {
        return buildResponse(HttpStatus.NOT_FOUND, "Endpoint not found.");
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponseDto<?>> exception(Exception e) {

        // Log the detail server-side, but never leak stack traces or internals to the client.
        logger.error("Unhandled exception while processing request.", e);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again."
        );
    }


    private ResponseEntity<ApiResponseDto<?>> buildResponse(HttpStatus status, String message) {

        return new ResponseEntity<>(
                new ApiResponseDto<>(EMPTY_MAP, status, message),
                status
        );
    }
}
