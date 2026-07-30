package com.shopflow.cart.config;

import com.shopflow.cart.client.CatalogServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

/**
 * Configures the RestClient used to talk to catalog-service and exposes a
 * typed @HttpExchange client (CatalogServiceClient) built via
 * HttpServiceProxyFactory. Base URL is driven by cart.catalog-service.base-url
 * (env var CATALOG_SERVICE_URL), which defaults to the ACA internal DNS name
 * of catalog-service.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient catalogRestClient(
            @Value("${cart.catalog-service.base-url}") String baseUrl,
            @Value("${cart.catalog-service.connect-timeout-ms:2000}") long connectTimeoutMs,
            @Value("${cart.catalog-service.read-timeout-ms:3000}") long readTimeoutMs) {

        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofMillis(connectTimeoutMs))
                .withReadTimeout(Duration.ofMillis(readTimeoutMs));

        ClientHttpRequestFactory requestFactory = ClientHttpRequestFactoryBuilder.detect().build(settings);

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    public CatalogServiceClient catalogServiceClient(RestClient catalogRestClient) {
        RestClientAdapter adapter = RestClientAdapter.create(catalogRestClient);
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();
        return factory.createClient(CatalogServiceClient.class);
    }
}
