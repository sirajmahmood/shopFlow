package com.shopflow.catalog.mapper;

import com.shopflow.catalog.dto.CategoryRequest;
import com.shopflow.catalog.dto.CategoryResponse;
import com.shopflow.catalog.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }

    public Category toEntity(CategoryRequest request) {
        return new Category(request.name(), request.slug());
    }

    public void updateEntity(Category category, CategoryRequest request) {
        category.setName(request.name());
        category.setSlug(request.slug());
    }
}
