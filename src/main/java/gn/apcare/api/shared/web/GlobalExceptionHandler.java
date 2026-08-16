package gn.apcare.api.shared.web;

import java.time.Instant;
import java.util.LinkedHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import gn.apcare.api.catalog.application.CatalogNotFoundException;
import gn.apcare.api.auth.application.AuthException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    ResponseEntity<ApiError> handleAuth(AuthException exception) {
        var status = switch (exception.getCode()) {
            case "PHONE_ALREADY_USED", "EMAIL_ALREADY_USED" -> HttpStatus.CONFLICT;
            case "INVALID_CREDENTIALS", "INVALID_REFRESH_TOKEN" -> HttpStatus.UNAUTHORIZED;
            case "ACCOUNT_DISABLED" -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.NOT_FOUND;
        };
        return ResponseEntity.status(status).body(new ApiError(
                exception.getCode(), exception.getMessage(), java.util.Map.of(), Instant.now()));
    }

    @ExceptionHandler(CatalogNotFoundException.class)
    ResponseEntity<ApiError> handleNotFound(CatalogNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                "NOT_FOUND", exception.getMessage(), java.util.Map.of(), Instant.now()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        var errors = new LinkedHashMap<String, String>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        return ResponseEntity.badRequest().body(new ApiError(
                "VALIDATION_ERROR",
                "Certaines informations sont invalides.",
                errors,
                Instant.now()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiError(
                "INTERNAL_ERROR",
                "Une erreur inattendue est survenue.",
                java.util.Map.of(),
                Instant.now()));
    }
}
