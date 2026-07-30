package com.shopflow.cart.client;

import com.shopflow.cart.dto.ProductResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/**
 * Declarative HTTP interface client for catalog-service, backed by a RestClient
 * (see RestClientConfig). This is the modern Spring 6+/Boot 3+ approach to
 * typed HTTP clients (@HttpExchange), used in place of Feign/OpenFeign.
 */
public interface CatalogServiceClient {

    @GetExchange("/api/v1/products/{id}")
    ProductResponse getProduct(@PathVariable("id") Long id);
}
