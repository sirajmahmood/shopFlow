package com.shopflow.catalog.exception;

/**
 * Thrown when an upload/read against the Azure Blob Storage container fails.
 */
public class BlobStorageException extends RuntimeException {

    public BlobStorageException(String message, Throwable cause) {
        super(message, cause);
    }

    public BlobStorageException(String message) {
        super(message);
    }
}
