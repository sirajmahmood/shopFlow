package com.shopflow.catalog.exception;

/**
 * Thrown when a requested entity (Product, Category, ...) cannot be found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException forEntity(String entityName, Object id) {
        return new ResourceNotFoundException(entityName + " with id '" + id + "' was not found");
    }
}
