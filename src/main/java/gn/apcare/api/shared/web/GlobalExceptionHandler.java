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
import gn.apcare.api.cart.application.CartException;
import gn.apcare.api.orders.application.CheckoutException;
import gn.apcare.api.payments.application.PaymentException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PaymentException.class)
    ResponseEntity<ApiError> handlePayment(PaymentException exception) {
        var status = switch (exception.getCode()) {
            case "ORDER_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "INVALID_WEBHOOK_SIGNATURE" -> HttpStatus.UNAUTHORIZED;
            case "DJOMY_UNAVAILABLE" -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ApiError(exception.getCode(), exception.getMessage(), java.util.Map.of(), Instant.now()));
    }

    @ExceptionHandler(CheckoutException.class)
    ResponseEntity<ApiError> handleCheckout(CheckoutException exception) {
        var status = switch (exception.getCode()) {
            case "STOCK_CHANGED" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ApiError(exception.getCode(), exception.getMessage(), java.util.Map.of(), Instant.now()));
    }

    @ExceptionHandler(CartException.class)
    ResponseEntity<ApiError> handleCart(CartException exception) {
        var status = switch (exception.getCode()) {
            case "PRODUCT_NOT_FOUND", "CART_ITEM_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "INSUFFICIENT_STOCK", "PRODUCT_UNAVAILABLE" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ApiError(exception.getCode(), exception.getMessage(), java.util.Map.of(), Instant.now()));
    }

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
