package com.shopflow.catalog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopflow.catalog.dto.ProductRequest;
import com.shopflow.catalog.dto.ProductResponse;
import com.shopflow.catalog.exception.ResourceNotFoundException;
import com.shopflow.catalog.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @Test
    void getProduct_returns200_withProductBody() throws Exception {
        ProductResponse response = new ProductResponse(10L, "ELEC-0001", "Headphones", "desc",
                new BigDecimal("199.99"), "USD", 1L, "Electronics", null, 150, true,
                OffsetDateTime.now(), OffsetDateTime.now());
        when(productService.findById(10L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/products/{id}", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.sku").value("ELEC-0001"));
    }

    @Test
    void getProduct_returns404_whenNotFound() throws Exception {
        when(productService.findById(999L)).thenThrow(ResourceNotFoundException.forEntity("Product", 999L));

        mockMvc.perform(get("/api/v1/products/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listProducts_returns200_withPagedBody() throws Exception {
        ProductResponse response = new ProductResponse(10L, "ELEC-0001", "Headphones", "desc",
                new BigDecimal("199.99"), "USD", 1L, "Electronics", null, 150, true,
                OffsetDateTime.now(), OffsetDateTime.now());
        Page<ProductResponse> page = new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1);
        when(productService.findAll(any(), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("ELEC-0001"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createProduct_returns400_whenValidationFails() throws Exception {
        ProductRequest invalidRequest = new ProductRequest("", "", null, null, "US", null, null, -1, null);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }
}
