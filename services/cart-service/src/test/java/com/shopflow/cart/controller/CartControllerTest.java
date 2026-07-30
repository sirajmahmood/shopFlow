package com.shopflow.cart.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopflow.cart.dto.AddItemRequest;
import com.shopflow.cart.dto.CartItemResponse;
import com.shopflow.cart.dto.CartResponse;
import com.shopflow.cart.exception.CatalogServiceUnavailableException;
import com.shopflow.cart.service.CartService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CartController.class)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CartService cartService;

    @Test
    void getCart_returns200_withCartBody() throws Exception {
        CartItemResponse item = new CartItemResponse(10L, "Headphones", 2, new BigDecimal("199.99"), "USD", new BigDecimal("399.98"));
        CartResponse response = new CartResponse("guest-123", List.of(item), new BigDecimal("399.98"), "USD", Instant.now(), Instant.now());
        when(cartService.getCart("guest-123")).thenReturn(response);

        mockMvc.perform(get("/api/v1/carts/{cartId}", "guest-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId").value("guest-123"))
                .andExpect(jsonPath("$.items[0].productId").value(10))
                .andExpect(jsonPath("$.subtotal").value(399.98));
    }

    @Test
    void addItem_returns400_whenQuantityInvalid() throws Exception {
        AddItemRequest invalidRequest = new AddItemRequest(10L, 0);

        mockMvc.perform(post("/api/v1/carts/{cartId}/items", "guest-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addItem_returns503_whenCatalogServiceUnavailable() throws Exception {
        AddItemRequest request = new AddItemRequest(10L, 1);
        when(cartService.addItem(eq("guest-123"), any()))
                .thenThrow(new CatalogServiceUnavailableException("catalog-service is unreachable"));

        mockMvc.perform(post("/api/v1/carts/{cartId}/items", "guest-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }
}
