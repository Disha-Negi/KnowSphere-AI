package com.knowsphere.common.exception;

import com.knowsphere.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import com.knowsphere.common.exception.DocumentProcessingException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // =========================================================
    // 400 - BAD REQUEST
    // =========================================================

    @ExceptionHandler({
            BadRequestException.class,
            IllegalArgumentException.class,
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(
            Exception e) {

        String message = e.getMessage();

        if (message == null || message.isBlank()) {
            message = "Invalid request";
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<>(
                        false,
                        message,
                        null
                ));
    }
    // =========================================================
// 400 - VALIDATION ERROR
// =========================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException e) {

        String message = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<>(
                        false,
                        message,
                        null
                ));
    }

    // =========================================================
    // 401 - AUTHENTICATION REQUIRED
    // =========================================================

    @ExceptionHandler(AuthenticationRequiredException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationRequired(
            AuthenticationRequiredException e) {

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }

    // =========================================================
    // 403 - FORBIDDEN
    // =========================================================

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(
            UnauthorizedException e) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }

    // =========================================================
    // 404 - RESOURCE NOT FOUND
    // =========================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(
            ResourceNotFoundException e) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }

    // =========================================================
    // 409 - DUPLICATE RESOURCE
    // =========================================================

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(
            DuplicateResourceException e) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }

    // =========================================================
    // 429 - AI QUOTA EXCEEDED
    // =========================================================

    @ExceptionHandler(AIQuotaExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleAIQuota(
            AIQuotaExceededException e) {

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }

    // =========================================================
    // 503 - AI SERVICE UNAVAILABLE
    // =========================================================

    @ExceptionHandler(AIServiceUnavailableException.class)
    public ResponseEntity<ApiResponse<Void>> handleAIUnavailable(
            AIServiceUnavailableException e) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }
    // =========================================================
// 502 - AI AUTHENTICATION FAILURE
// =========================================================

    @ExceptionHandler(AIAuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAIAuthentication(
            AIAuthenticationException e) {

        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }




    // =========================================================
    // 500 - UNEXPECTED SERVER ERROR
    // =========================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(
            Exception e) {

        // Keep the real error in the server logs,
        // but don't expose internal implementation details
        // to the frontend/client.
        e.printStackTrace();

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse<>(
                        false,
                        "An unexpected server error occurred",
                        null
                ));
    }
    // =========================================================
// 500 - DOCUMENT PROCESSING ERROR
// =========================================================

    @ExceptionHandler(DocumentProcessingException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentProcessing(
            DocumentProcessingException e) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse<>(
                        false,
                        e.getMessage(),
                        null
                ));
    }
}