package com.shopflow.order.service;

import com.shopflow.order.client.CartServiceGateway;
import com.shopflow.order.dto.CartResponse;
import com.shopflow.order.dto.OrderResponse;
import com.shopflow.order.entity.Order;
import com.shopflow.order.entity.OrderItem;
import com.shopflow.order.entity.OrderStatus;
import com.shopflow.order.exception.EmptyCartException;
import com.shopflow.order.exception.InvalidOrderStatusTransitionException;
import com.shopflow.order.exception.ResourceNotFoundException;
import com.shopflow.order.mapper.OrderMapper;
import com.shopflow.order.repository.OrderRepository;
import com.shopflow.order.security.AuthenticatedUser;
import com.shopflow.order.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final CartServiceGateway cartServiceGateway;
    private final OrderMapper orderMapper;

    public OrderService(OrderRepository orderRepository, CartServiceGateway cartServiceGateway, OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.cartServiceGateway = cartServiceGateway;
        this.orderMapper = orderMapper;
    }

    /**
     * Places an order from the caller's current cart contents: fetches the
     * cart from cart-service, snapshots product name/price into OrderItems,
     * persists the order, then clears the cart. If clearing the cart fails
     * after the order was already persisted, the order still stands — we log
     * loudly rather than roll back a paid/placed order over a cleanup step.
     */
    @Transactional
    public OrderResponse placeOrder(AuthenticatedUser principal, String bearerToken) {
        UUID userId = principal.userId();
        CartResponse cart = cartServiceGateway.fetchCart(userId, bearerToken);

        if (cart == null || cart.isEmpty()) {
            throw new EmptyCartException("Cannot place an order from an empty cart");
        }

        String currency = cart.currency() != null ? cart.currency() : "USD";

        Order order = Order.builder()
                .userId(userId)
                .status(OrderStatus.PENDING)
                .currency(currency)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (var cartItem : cart.items()) {
            OrderItem item = OrderItem.builder()
                    .productId(cartItem.productId())
                    .productName(cartItem.productName())
                    .unitPrice(cartItem.unitPrice())
                    .quantity(cartItem.quantity())
                    .build();
            order.addItem(item);
            total = total.add(item.lineTotal());
        }
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);

        try {
            cartServiceGateway.clearCart(userId, bearerToken);
        } catch (RuntimeException ex) {
            log.error("Order {} was placed for user {} but clearing the cart afterwards failed: {}",
                    saved.getId(), userId, ex.getMessage(), ex);
            // Intentionally not rethrown: the order is valid and already committed.
        }

        return orderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersForUser(UUID userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(orderMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId, AuthenticatedUser principal) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order %s not found".formatted(orderId)));

        boolean isOwner = order.getUserId().equals(principal.userId());
        boolean isAdmin = principal.role() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ResourceNotFoundException("Order %s not found".formatted(orderId));
        }

        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order %s not found".formatted(orderId)));

        if (!order.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidOrderStatusTransitionException(order.getStatus(), newStatus);
        }

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);
        return orderMapper.toResponse(saved);
    }
}
