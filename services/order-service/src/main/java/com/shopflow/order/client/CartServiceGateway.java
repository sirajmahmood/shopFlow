package com.shopflow.order.client;

import com.shopflow.order.dto.CartResponse;
import com.shopflow.order.exception.CartServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.UUID;

/**
 * Wraps CartClient with spring-retry so transient network blips don't fail
 * order placement outright, and translates final failures into a
 * CartServiceException that GlobalExceptionHandler turns into a 502/503 with
 * a clear message.
 */
@Component
public class CartServiceGateway {

    private static final Logger log = LoggerFactory.getLogger(CartServiceGateway.class);

    private final CartClient cartClient;

    public CartServiceGateway(CartClient cartClient) {
        this.cartClient = cartClient;
    }

    @Retryable(
            retryFor = {ResourceAccessException.class, RestClientResponseException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 300, multiplier = 2.0)
    )
    public CartResponse fetchCart(UUID userId, String bearerToken) {
        log.debug("Fetching cart for user {} from cart-service", userId);
        return cartClient.getCart(userId, bearerToken);
    }

    @Recover
    public CartResponse recoverFetchCart(RestClientException ex, UUID userId, String bearerToken) {
        throw toCartServiceException(ex, "fetch");
    }

    @Retryable(
            retryFor = {ResourceAccessException.class, RestClientResponseException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 300, multiplier = 2.0)
    )
    public void clearCart(UUID userId, String bearerToken) {
        log.debug("Clearing cart for user {} via cart-service", userId);
        cartClient.clearCart(userId, bearerToken);
    }

    @Recover
    public void recoverClearCart(RestClientException ex, UUID userId, String bearerToken) {
        throw toCartServiceException(ex, "clear");
    }

    private CartServiceException toCartServiceException(RestClientException ex, String operation) {
        if (ex instanceof RestClientResponseException responseEx) {
            HttpStatus upstreamStatus = HttpStatus.resolve(responseEx.getStatusCode().value());
            if (upstreamStatus != null && upstreamStatus.is5xxServerError()) {
                return new CartServiceException(
                        "cart-service returned an error while trying to " + operation + " the cart. Please try again shortly.",
                        HttpStatus.BAD_GATEWAY, ex);
            }
            return new CartServiceException(
                    "cart-service rejected the " + operation + " cart request (status "
                            + responseEx.getStatusCode().value() + ")",
                    HttpStatus.BAD_GATEWAY, ex);
        }
        // Connection refused / timeout / DNS failure etc.
        return new CartServiceException(
                "cart-service is currently unavailable. Please try again shortly.",
                HttpStatus.SERVICE_UNAVAILABLE, ex);
    }
}
