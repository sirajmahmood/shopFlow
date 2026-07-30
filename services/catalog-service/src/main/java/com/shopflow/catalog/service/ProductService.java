package com.shopflow.catalog.service;

import com.shopflow.catalog.config.CacheConfig;
import com.shopflow.catalog.dto.ProductRequest;
import com.shopflow.catalog.dto.ProductResponse;
import com.shopflow.catalog.entity.Category;
import com.shopflow.catalog.entity.Product;
import com.shopflow.catalog.exception.ResourceNotFoundException;
import com.shopflow.catalog.mapper.ProductMapper;
import com.shopflow.catalog.repository.CategoryRepository;
import com.shopflow.catalog.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final BlobStorageService blobStorageService;

    public ProductService(ProductRepository productRepository,
                           CategoryRepository categoryRepository,
                           ProductMapper productMapper,
                           BlobStorageService blobStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productMapper = productMapper;
        this.blobStorageService = blobStorageService;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.PRODUCTS_CACHE,
            key = "T(String).format('cat=%s;active=%s;page=%d;size=%d;sort=%s', #categoryId, #active, #pageable.pageNumber, #pageable.pageSize, #pageable.sort)")
    public Page<ProductResponse> findAll(Long categoryId, Boolean active, Pageable pageable) {
        Page<Product> page;
        if (categoryId != null && active != null) {
            page = productRepository.findByCategoryIdAndActive(categoryId, active, pageable);
        } else if (categoryId != null) {
            page = productRepository.findByCategoryId(categoryId, pageable);
        } else if (active != null) {
            page = productRepository.findByActive(active, pageable);
        } else {
            page = productRepository.findAll(pageable);
        }
        return page.map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.PRODUCT_CACHE, key = "#id")
    public ProductResponse findById(Long id) {
        return productMapper.toResponse(getOrThrow(id));
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true)
    })
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new IllegalArgumentException("A product with sku '" + request.sku() + "' already exists");
        }
        Category category = getCategoryOrThrow(request.categoryId());
        Product saved = productRepository.save(productMapper.toEntity(request, category));
        return productMapper.toResponse(saved);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.PRODUCT_CACHE, key = "#id")
    })
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getOrThrow(id);
        Category category = getCategoryOrThrow(request.categoryId());
        productMapper.updateEntity(product, request, category);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.PRODUCT_CACHE, key = "#id")
    })
    public void delete(Long id) {
        Product product = getOrThrow(id);
        productRepository.delete(product);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.PRODUCT_CACHE, key = "#id")
    })
    public ProductResponse uploadImage(Long id, MultipartFile file) {
        Product product = getOrThrow(id);
        String extension = extractExtension(file.getOriginalFilename());
        String blobName = "product-" + id + "-" + UUID.randomUUID() + extension;
        String blobUrl = blobStorageService.upload(file, blobName);
        product.setImageUrl(blobUrl);
        return productMapper.toResponse(productRepository.save(product));
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.'));
    }

    private Product getOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.forEntity("Product", id));
    }

    private Category getCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> ResourceNotFoundException.forEntity("Category", categoryId));
    }
}
