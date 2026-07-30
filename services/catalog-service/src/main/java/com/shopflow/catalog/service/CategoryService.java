package com.shopflow.catalog.service;

import com.shopflow.catalog.config.CacheConfig;
import com.shopflow.catalog.dto.CategoryRequest;
import com.shopflow.catalog.dto.CategoryResponse;
import com.shopflow.catalog.entity.Category;
import com.shopflow.catalog.exception.ResourceNotFoundException;
import com.shopflow.catalog.mapper.CategoryMapper;
import com.shopflow.catalog.repository.CategoryRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "'all'")
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CATEGORIES_CACHE, key = "#id")
    public CategoryResponse findById(Long id) {
        return categoryMapper.toResponse(getOrThrow(id));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new IllegalArgumentException("A category with slug '" + request.slug() + "' already exists");
        }
        Category saved = categoryRepository.save(categoryMapper.toEntity(request));
        return categoryMapper.toResponse(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getOrThrow(id);
        categoryMapper.updateEntity(category, request);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES_CACHE, allEntries = true)
    public void delete(Long id) {
        Category category = getOrThrow(id);
        categoryRepository.delete(category);
    }

    private Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.forEntity("Category", id));
    }
}
