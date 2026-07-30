package com.shopflow.cart.exception;

/**
 * Thrown when catalog-service cannot be reached (after retries) or returns an
 * unexpected server-side error. Mapped to HTTP 503 by GlobalExceptionHandler.
 */
public class CatalogServiceUnavailableException extends RuntimeException {

    public CatalogServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public CatalogServiceUnavailableException(String message) {
        super(message);
    }
}
