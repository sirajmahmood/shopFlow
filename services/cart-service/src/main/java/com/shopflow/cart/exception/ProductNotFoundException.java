package com.shopflow.cart.exception;

/**
 * Thrown when catalog-service reports (via 404) that a product does not exist,
 * or the item being updated/removed is not present in the cart.
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Long productId) {
        super("Product with id '" + productId + "' was not found");
    }

    public ProductNotFoundException(String message) {
        super(message);
    }
}
