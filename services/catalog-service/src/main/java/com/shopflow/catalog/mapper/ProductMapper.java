package com.shopflow.catalog.mapper;

import com.shopflow.catalog.dto.ProductRequest;
import com.shopflow.catalog.dto.ProductResponse;
import com.shopflow.catalog.entity.Category;
import com.shopflow.catalog.entity.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductResponse toResponse(Product product) {
        if (product == null) {
            return null;
        }
        Category category = product.getCategory();
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCurrency(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                product.getImageUrl(),
                product.getStockQuantity(),
                product.getActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    public Product toEntity(ProductRequest request, Category category) {
        Product product = new Product();
        applyRequest(product, request, category);
        return product;
    }

    public void updateEntity(Product product, ProductRequest request, Category category) {
        applyRequest(product, request, category);
    }

    private void applyRequest(Product product, ProductRequest request, Category category) {
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCurrency(request.currency());
        product.setCategory(category);
        if (request.imageUrl() != null) {
            product.setImageUrl(request.imageUrl());
        }
        product.setStockQuantity(request.stockQuantity());
        product.setActive(request.active() != null ? request.active() : Boolean.TRUE);
    }
}
