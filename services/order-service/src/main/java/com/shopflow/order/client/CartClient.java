package com.shopflow.order.client;

import com.shopflow.order.dto.CartResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;

import java.util.UUID;

/**
 * Typed HTTP client for cart-service, declared with Spring's @HttpExchange
 * and backed by RestClient (see RestClientConfig). Base URL comes from the
 * CART_SERVICE_URL environment variable.
 */
public interface CartClient {

    @GetExchange("/api/v1/carts/{userId}")
    CartResponse getCart(@PathVariable("userId") UUID userId, @RequestHeader("Authorization") String authorization);

    @DeleteExchange("/api/v1/carts/{userId}")
    void clearCart(@PathVariable("userId") UUID userId, @RequestHeader("Authorization") String authorization);
}
