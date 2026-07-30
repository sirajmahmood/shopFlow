package com.shopflow.cart.service;

import com.shopflow.cart.client.CatalogClientService;
import com.shopflow.cart.dto.AddItemRequest;
import com.shopflow.cart.dto.CartResponse;
import com.shopflow.cart.dto.ProductResponse;
import com.shopflow.cart.dto.UpdateItemRequest;
import com.shopflow.cart.entity.Cart;
import com.shopflow.cart.entity.CartItem;
import com.shopflow.cart.exception.CartNotFoundException;
import com.shopflow.cart.exception.ProductNotFoundException;
import com.shopflow.cart.mapper.CartMapper;
import com.shopflow.cart.repository.CartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CatalogClientService catalogClientService;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartService(cartRepository, new CartMapper(), catalogClientService, 7L);
    }

    @Test
    void getCart_returnsEmptyTransientCart_whenNoneExists() {
        when(cartRepository.findById("guest-123")).thenReturn(Optional.empty());

        CartResponse response = cartService.getCart("guest-123");

        assertThat(response.cartId()).isEqualTo("guest-123");
        assertThat(response.items()).isEmpty();
        assertThat(response.subtotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void addItem_createsNewCartWithPricedItem_whenCartDoesNotExist() {
        when(cartRepository.findById("guest-123")).thenReturn(Optional.empty());
        when(catalogClientService.fetchProduct(10L))
                .thenReturn(new ProductResponse(10L, "ELEC-0001", "Headphones", new BigDecimal("199.99"), "USD", true, 150));
        ArgumentCaptor<Cart> captor = ArgumentCaptor.forClass(Cart.class);
        when(cartRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        CartResponse response = cartService.addItem("guest-123", new AddItemRequest(10L, 2));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(2);
        assertThat(response.subtotal()).isEqualByComparingTo(new BigDecimal("399.98"));
        assertThat(captor.getValue().getTtlSeconds()).isEqualTo(7L * 24 * 60 * 60);
    }

    @Test
    void addItem_mergesQuantity_whenProductAlreadyInCart() {
        Cart existingCart = new Cart("guest-123");
        existingCart.getItems().add(new CartItem(10L, "Headphones", 1, new BigDecimal("199.99"), "USD"));
        when(cartRepository.findById("guest-123")).thenReturn(Optional.of(existingCart));
        when(catalogClientService.fetchProduct(10L))
                .thenReturn(new ProductResponse(10L, "ELEC-0001", "Headphones", new BigDecimal("199.99"), "USD", true, 150));
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CartResponse response = cartService.addItem("guest-123", new AddItemRequest(10L, 3));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(4);
    }

    @Test
    void updateItemQuantity_throwsCartNotFoundException_whenCartMissing() {
        when(cartRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.updateItemQuantity("missing", 10L, new UpdateItemRequest(2)))
                .isInstanceOf(CartNotFoundException.class);
    }

    @Test
    void removeItem_throwsProductNotFoundException_whenItemNotInCart() {
        Cart cart = new Cart("guest-123");
        when(cartRepository.findById("guest-123")).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> cartService.removeItem("guest-123", 999L))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void clearCart_deletesCart_whenItExists() {
        when(cartRepository.existsById("guest-123")).thenReturn(true);

        cartService.clearCart("guest-123");

        org.mockito.Mockito.verify(cartRepository).deleteById(eq("guest-123"));
    }
}
