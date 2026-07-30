package com.shopflow.catalog.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI catalogServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("ShopFlow Catalog Service API")
                .description("Product catalog: categories, products, and product image uploads.")
                .version("v1")
                .contact(new Contact().name("ShopFlow Platform Team")));
    }
}
