package com.shopflow.cart.client;

import com.shopflow.cart.dto.ProductResponse;
import com.shopflow.cart.exception.CatalogServiceUnavailableException;
import com.shopflow.cart.exception.ProductNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Wraps CatalogServiceClient with a bounded retry (spring-retry) for transient
 * connectivity failures against catalog-service, and translates HTTP outcomes
 * into cart-service's own exception types so downstream failures degrade
 * gracefully (503) instead of leaking raw HTTP client exceptions.
 */
@Service
public class CatalogClientService {

    private static final Logger log = LoggerFactory.getLogger(CatalogClientService.class);

    private final CatalogServiceClient catalogServiceClient;

    public CatalogClientService(CatalogServiceClient catalogServiceClient) {
        this.catalogServiceClient = catalogServiceClient;
    }

    @Retryable(
            retryFor = {ResourceAccessException.class, HttpServerErrorException.class},
            maxAttemptsExpression = "${cart.catalog-service.retry.max-attempts:3}",
            backoff = @Backoff(
                    delayExpression = "${cart.catalog-service.retry.backoff-initial-ms:200}",
                    multiplierExpression = "${cart.catalog-service.retry.backoff-multiplier:2.0}"))
    public ProductResponse fetchProduct(Long productId) {
        try {
            ProductResponse product = catalogServiceClient.getProduct(productId);
            if (product == null) {
                throw new ProductNotFoundException(productId);
            }
            return product;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductNotFoundException(productId);
        } catch (RestClientResponseException e) {
            // Non-404 client/server error surfaced by catalog-service itself.
            log.warn("catalog-service returned status {} for product {}", e.getStatusCode(), productId);
            throw new CatalogServiceUnavailableException(
                    "catalog-service returned an unexpected status: " + e.getStatusCode(), e);
        }
    }

    @Recover
    public ProductResponse recoverFromConnectivityFailure(ResourceAccessException e, Long productId) {
        log.error("catalog-service unreachable after retries while fetching product {}", productId, e);
        throw new CatalogServiceUnavailableException(
                "catalog-service is unreachable, please try again shortly", e);
    }

    @Recover
    public ProductResponse recoverFromServerError(HttpServerErrorException e, Long productId) {
        log.error("catalog-service kept returning 5xx after retries while fetching product {}", productId, e);
        throw new CatalogServiceUnavailableException(
                "catalog-service is currently unhealthy, please try again shortly", e);
    }
}
