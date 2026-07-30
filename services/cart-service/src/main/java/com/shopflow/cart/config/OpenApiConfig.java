package com.shopflow.cart.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cartServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("ShopFlow Cart Service API")
                .description("Redis-backed shopping cart: get, add item, update quantity, remove item, clear cart.")
                .version("v1")
                .contact(new Contact().name("ShopFlow Platform Team")));
    }
}
