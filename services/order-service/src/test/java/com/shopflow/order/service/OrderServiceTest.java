package com.shopflow.order.service;

import com.shopflow.order.client.CartServiceGateway;
import com.shopflow.order.dto.CartItemResponse;
import com.shopflow.order.dto.CartResponse;
import com.shopflow.order.dto.OrderResponse;
import com.shopflow.order.entity.Order;
import com.shopflow.order.entity.OrderStatus;
import com.shopflow.order.exception.EmptyCartException;
import com.shopflow.order.exception.InvalidOrderStatusTransitionException;
import com.shopflow.order.exception.ResourceNotFoundException;
import com.shopflow.order.mapper.OrderMapper;
import com.shopflow.order.repository.OrderRepository;
import com.shopflow.order.security.AuthenticatedUser;
import com.shopflow.order.security.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CartServiceGateway cartServiceGateway;

    @Captor
    private ArgumentCaptor<Order> orderCaptor;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, cartServiceGateway, new OrderMapper());
    }

    @Test
    void placeOrderBuildsItemsAndComputesTotalFromCart() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(userId, "jane@example.com", Role.CUSTOMER);
        String bearerToken = "Bearer test-token";

        CartResponse cart = new CartResponse(userId, List.of(
                new CartItemResponse(UUID.randomUUID(), "Widget", new BigDecimal("9.99"), 2),
                new CartItemResponse(UUID.randomUUID(), "Gadget", new BigDecimal("19.50"), 1)
        ), "USD");

        when(cartServiceGateway.fetchCart(userId, bearerToken)).thenReturn(cart);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(UUID.randomUUID());
            o.setCreatedAt(Instant.now());
            o.setUpdatedAt(Instant.now());
            return o;
        });

        OrderResponse response = orderService.placeOrder(principal, bearerToken);

        assertThat(response.totalAmount()).isEqualByComparingTo("39.48");
        assertThat(response.items()).hasSize(2);
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.currency()).isEqualTo("USD");

        verify(orderRepository).save(orderCaptor.capture());
        assertThat(orderCaptor.getValue().getItems()).hasSize(2);
        verify(cartServiceGateway).clearCart(userId, bearerToken);
    }

    @Test
    void placeOrderRejectsEmptyCart() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(userId, "jane@example.com", Role.CUSTOMER);

        when(cartServiceGateway.fetchCart(userId, "Bearer token")).thenReturn(new CartResponse(userId, List.of(), "USD"));

        assertThatThrownBy(() -> orderService.placeOrder(principal, "Bearer token"))
                .isInstanceOf(EmptyCartException.class);

        verify(orderRepository, never()).save(any());
        verify(cartServiceGateway, never()).clearCart(any(), any());
    }

    @Test
    void placeOrderStillReturnsOrderWhenCartClearFails() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(userId, "jane@example.com", Role.CUSTOMER);
        String bearerToken = "Bearer token";

        CartResponse cart = new CartResponse(userId,
                List.of(new CartItemResponse(UUID.randomUUID(), "Widget", new BigDecimal("5.00"), 1)), "USD");

        when(cartServiceGateway.fetchCart(userId, bearerToken)).thenReturn(cart);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(UUID.randomUUID());
            o.setCreatedAt(Instant.now());
            o.setUpdatedAt(Instant.now());
            return o;
        });
        doThrow(new RuntimeException("cart-service down")).when(cartServiceGateway).clearCart(userId, bearerToken);

        OrderResponse response = orderService.placeOrder(principal, bearerToken);

        assertThat(response).isNotNull();
        assertThat(response.totalAmount()).isEqualByComparingTo("5.00");
    }

    @Test
    void getOrderReturnsOrderForOwner() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(userId, "jane@example.com", Role.CUSTOMER);

        Order order = Order.builder()
                .id(orderId)
                .userId(userId)
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("10.00"))
                .currency("USD")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrder(orderId, principal);

        assertThat(response.id()).isEqualTo(orderId);
    }

    @Test
    void getOrderHidesOtherUsersOrderAsNotFound() {
        UUID ownerId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(requesterId, "intruder@example.com", Role.CUSTOMER);

        Order order = Order.builder()
                .id(orderId)
                .userId(ownerId)
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.TEN)
                .currency("USD")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.getOrder(orderId, principal))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getOrderAllowsAdminToViewAnyOrder() {
        UUID ownerId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuthenticatedUser admin = new AuthenticatedUser(adminId, "admin@example.com", Role.ADMIN);

        Order order = Order.builder()
                .id(orderId)
                .userId(ownerId)
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.TEN)
                .currency("USD")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrder(orderId, admin);

        assertThat(response.id()).isEqualTo(orderId);
    }

    @Test
    void updateStatusAppliesValidTransition() {
        UUID orderId = UUID.randomUUID();
        Order order = Order.builder()
                .id(orderId)
                .userId(UUID.randomUUID())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.TEN)
                .currency("USD")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.updateStatus(orderId, OrderStatus.CONFIRMED);

        assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void updateStatusRejectsIllegalTransition() {
        UUID orderId = UUID.randomUUID();
        Order order = Order.builder()
                .id(orderId)
                .userId(UUID.randomUUID())
                .status(OrderStatus.DELIVERED)
                .totalAmount(BigDecimal.TEN)
                .currency("USD")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(orderId, OrderStatus.PENDING))
                .isInstanceOf(InvalidOrderStatusTransitionException.class);

        verify(orderRepository, never()).save(any());
    }
}
