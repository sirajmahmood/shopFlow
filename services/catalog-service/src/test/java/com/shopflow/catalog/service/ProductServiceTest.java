package com.shopflow.catalog.service;

import com.shopflow.catalog.dto.ProductRequest;
import com.shopflow.catalog.dto.ProductResponse;
import com.shopflow.catalog.entity.Category;
import com.shopflow.catalog.entity.Product;
import com.shopflow.catalog.exception.ResourceNotFoundException;
import com.shopflow.catalog.mapper.ProductMapper;
import com.shopflow.catalog.repository.CategoryRepository;
import com.shopflow.catalog.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BlobStorageService blobStorageService;

    private ProductMapper productMapper;

    private ProductService productService;

    private Category category;
    private Product product;

    @BeforeEach
    void setUp() {
        productMapper = new ProductMapper();
        productService = new ProductService(productRepository, categoryRepository, productMapper, blobStorageService);

        category = new Category("Electronics", "electronics");
        category.setId(1L);

        product = new Product();
        product.setId(10L);
        product.setSku("ELEC-0001");
        product.setName("Headphones");
        product.setPrice(new BigDecimal("199.99"));
        product.setCurrency("USD");
        product.setCategory(category);
        product.setStockQuantity(150);
        product.setActive(true);
    }

    @Test
    void findById_returnsMappedProduct_whenFound() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.findById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.sku()).isEqualTo("ELEC-0001");
        assertThat(response.categoryId()).isEqualTo(1L);
    }

    @Test
    void findById_throwsResourceNotFoundException_whenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_throwsIllegalArgumentException_whenSkuAlreadyExists() {
        ProductRequest request = new ProductRequest("ELEC-0001", "Headphones", "desc",
                new BigDecimal("199.99"), "USD", 1L, null, 150, true);
        when(productRepository.existsBySku("ELEC-0001")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ELEC-0001");
    }

    @Test
    void create_savesProduct_whenSkuIsUniqueAndCategoryExists() {
        ProductRequest request = new ProductRequest("ELEC-0002", "Streaming Stick", "desc",
                new BigDecimal("49.99"), "USD", 1L, null, 300, true);
        when(productRepository.existsBySku("ELEC-0002")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(20L);
            return p;
        });

        ProductResponse response = productService.create(request);

        assertThat(response.id()).isEqualTo(20L);
        assertThat(response.sku()).isEqualTo("ELEC-0002");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void uploadImage_setsImageUrlFromBlobStorage() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(blobStorageService.upload(any(), any())).thenReturn("https://shopflowstorage.blob.core.windows.net/product-images/product-10-abc.png");
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "file", "image.png", "image/png", "fake-bytes".getBytes());

        ProductResponse response = productService.uploadImage(10L, file);

        assertThat(response.imageUrl()).isEqualTo("https://shopflowstorage.blob.core.windows.net/product-images/product-10-abc.png");
    }
}
