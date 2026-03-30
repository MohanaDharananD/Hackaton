package com.retail.ordering.exception;

import org.springframework.http.HttpStatus;

/**
 * Domain-level exception thrown when a business rule is violated or a
 * requested resource cannot be found / acted upon.
 *
 * <p>Carries an {@link HttpStatus} so that {@link GlobalExceptionHandler}
 * can map it to the correct HTTP response code without any additional
 * switch logic.</p>
 */
public class CustomException extends RuntimeException {

    private final HttpStatus status;

    public CustomException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public CustomException(String message) {
        super(message);
        this.status = HttpStatus.BAD_REQUEST;
    }

    public HttpStatus getStatus() {
        return status;
    }

    // ------------------------------------------------------------------ //
    // Convenience factory methods
    // ------------------------------------------------------------------ //

    public static CustomException notFound(String resource, String id) {
        return new CustomException(resource + " not found with id: " + id, HttpStatus.NOT_FOUND);
    }

    public static CustomException conflict(String message) {
        return new CustomException(message, HttpStatus.CONFLICT);
    }

    public static CustomException badRequest(String message) {
        return new CustomException(message, HttpStatus.BAD_REQUEST);
    }

    public static CustomException forbidden(String message) {
        return new CustomException(message, HttpStatus.FORBIDDEN);
    }

    public static CustomException insufficientStock(String productName, int available) {
        return new CustomException(
            String.format("Insufficient stock for '%s'. Available: %d", productName, available),
            HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
