package com.shopflow.cart.controller;

import com.shopflow.cart.dto.AddItemRequest;
import com.shopflow.cart.dto.CartResponse;
import com.shopflow.cart.dto.UpdateItemRequest;
import com.shopflow.cart.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shopping cart endpoints. cartId may be an authenticated userId or a guest
 * sessionId minted by the frontend/gateway — cart-service treats it opaquely.
 */
@RestController
@RequestMapping("/api/v1/carts/{cartId}")
@Tag(name = "Carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Get the cart for a given cartId (returns an empty cart if none exists yet)")
    public CartResponse getCart(@PathVariable String cartId) {
        return cartService.getCart(cartId);
    }

    @PostMapping("/items")
    @Operation(summary = "Add an item to the cart, pricing it via catalog-service")
    public CartResponse addItem(@PathVariable String cartId, @Valid @RequestBody AddItemRequest request) {
        return cartService.addItem(cartId, request);
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Update the quantity of an existing cart item")
    public CartResponse updateItemQuantity(@PathVariable String cartId,
                                            @PathVariable Long productId,
                                            @Valid @RequestBody UpdateItemRequest request) {
        return cartService.updateItemQuantity(cartId, productId, request);
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove an item from the cart")
    public CartResponse removeItem(@PathVariable String cartId, @PathVariable Long productId) {
        return cartService.removeItem(cartId, productId);
    }

    @DeleteMapping
    @Operation(summary = "Clear (delete) the entire cart")
    public ResponseEntity<Void> clearCart(@PathVariable String cartId) {
        cartService.clearCart(cartId);
        return ResponseEntity.noContent().build();
    }
}
