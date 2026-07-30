package com.shopflow.order.exception;

import org.springframework.http.HttpStatus;

/**
 * Raised when cart-service cannot be reached or fails after retries.
 * Carries the HTTP status GlobalExceptionHandler should respond with:
 * 503 for connectivity/timeout failures, 502 when cart-service itself
 * returned a server error.
 */
public class CartServiceException extends RuntimeException {

    private final HttpStatus status;

    public CartServiceException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
