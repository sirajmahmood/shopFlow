package com.shopflow.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopflow.order.dto.OrderItemResponse;
import com.shopflow.order.dto.OrderResponse;
import com.shopflow.order.dto.OrderStatusUpdateRequest;
import com.shopflow.order.entity.OrderStatus;
import com.shopflow.order.exception.ResourceNotFoundException;
import com.shopflow.order.security.AuthenticatedUser;
import com.shopflow.order.security.Role;
import com.shopflow.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller slice test — the JwtAuthenticationFilter/SecurityConfig aren't
 * pulled into a @WebMvcTest context, so the security context is populated
 * directly via SecurityMockMvcRequestPostProcessors to exercise
 * @AuthenticationPrincipal resolution. Full authn/authz behavior (filter +
 * method security) is exercised at integration-test/manual level.
 */
@WebMvcTest(controllers = OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    private static final UUID USER_ID = UUID.randomUUID();

    private UsernamePasswordAuthenticationToken customerAuth() {
        AuthenticatedUser principal = new AuthenticatedUser(USER_ID, "jane@example.com", Role.CUSTOMER);
        return new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
    }

    private UsernamePasswordAuthenticationToken adminAuth() {
        AuthenticatedUser principal = new AuthenticatedUser(UUID.randomUUID(), "admin@example.com", Role.ADMIN);
        return new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private OrderResponse sampleOrder(UUID id) {
        return new OrderResponse(
                id, USER_ID, OrderStatus.PENDING, new BigDecimal("29.99"), "USD",
                Instant.now(), Instant.now(),
                List.of(new OrderItemResponse(UUID.randomUUID(), UUID.randomUUID(), "Widget",
                        new BigDecimal("29.99"), 1, new BigDecimal("29.99")))
        );
    }

    @Test
    void placeOrderReturns201() throws Exception {
        OrderResponse response = sampleOrder(UUID.randomUUID());
        when(orderService.placeOrder(any(), eq("Bearer test-token"))).thenReturn(response);

        mockMvc.perform(post("/api/v1/orders")
                        .with(authentication(customerAuth()))
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(29.99));
    }

    @Test
    void getMyOrdersReturnsPagedList() throws Exception {
        OrderResponse response = sampleOrder(UUID.randomUUID());
        when(orderService.getOrdersForUser(eq(USER_ID), any()))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/v1/orders").with(authentication(customerAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("PENDING"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getOrderReturns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        OrderResponse response = sampleOrder(orderId);
        when(orderService.getOrder(eq(orderId), any())).thenReturn(response);

        mockMvc.perform(get("/api/v1/orders/{id}", orderId).with(authentication(customerAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()));
    }

    @Test
    void getOrderReturns404WhenNotFound() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.getOrder(eq(orderId), any()))
                .thenThrow(new ResourceNotFoundException("Order %s not found".formatted(orderId)));

        mockMvc.perform(get("/api/v1/orders/{id}", orderId).with(authentication(customerAuth())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateStatusReturns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        OrderResponse response = sampleOrder(orderId);
        when(orderService.updateStatus(eq(orderId), eq(OrderStatus.CONFIRMED))).thenReturn(response);

        OrderStatusUpdateRequest request = new OrderStatusUpdateRequest(OrderStatus.CONFIRMED);

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .with(authentication(adminAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatusRejectsMissingStatus() throws Exception {
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .with(authentication(adminAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
