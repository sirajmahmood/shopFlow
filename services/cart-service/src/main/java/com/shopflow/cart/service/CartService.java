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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartMapper cartMapper;
    private final CatalogClientService catalogClientService;
    private final long ttlSeconds;

    public CartService(CartRepository cartRepository,
                        CartMapper cartMapper,
                        CatalogClientService catalogClientService,
                        @Value("${cart.ttl-days:7}") long ttlDays) {
        this.cartRepository = cartRepository;
        this.cartMapper = cartMapper;
        this.catalogClientService = catalogClientService;
        this.ttlSeconds = ttlDays * 24 * 60 * 60;
    }

    /**
     * Returns the cart if it exists, or an empty (non-persisted) cart view
     * otherwise -- carts are created lazily on first item add.
     */
    public CartResponse getCart(String cartId) {
        Cart cart = cartRepository.findById(cartId).orElseGet(() -> emptyTransientCart(cartId));
        return cartMapper.toResponse(cart);
    }

    public CartResponse addItem(String cartId, AddItemRequest request) {
        ProductResponse product = catalogClientService.fetchProduct(request.productId());
        if (Boolean.FALSE.equals(product.active())) {
            throw new ProductNotFoundException("Product with id '" + request.productId() + "' is not currently available");
        }

        Cart cart = cartRepository.findById(cartId).orElseGet(() -> new Cart(cartId));

        Optional<CartItem> existing = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(request.productId()))
                .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + request.quantity());
            // Refresh the price snapshot to the latest catalog price on every add.
            item.setUnitPriceSnapshot(product.price());
            item.setCurrency(product.currency());
            item.setProductName(product.name());
        } else {
            cart.getItems().add(new CartItem(
                    product.id(),
                    product.name(),
                    request.quantity(),
                    product.price(),
                    product.currency()));
        }

        return cartMapper.toResponse(save(cart));
    }

    public CartResponse updateItemQuantity(String cartId, Long productId, UpdateItemRequest request) {
        Cart cart = getOrThrow(cartId);
        CartItem item = findItemOrThrow(cart, productId);
        item.setQuantity(request.quantity());
        return cartMapper.toResponse(save(cart));
    }

    public CartResponse removeItem(String cartId, Long productId) {
        Cart cart = getOrThrow(cartId);
        boolean removed = cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        if (!removed) {
            throw new ProductNotFoundException("Product with id '" + productId + "' is not in cart '" + cartId + "'");
        }
        return cartMapper.toResponse(save(cart));
    }

    public void clearCart(String cartId) {
        if (!cartRepository.existsById(cartId)) {
            throw new CartNotFoundException(cartId);
        }
        cartRepository.deleteById(cartId);
    }

    private Cart save(Cart cart) {
        cart.setUpdatedAt(Instant.now());
        cart.setTtlSeconds(ttlSeconds);
        return cartRepository.save(cart);
    }

    private Cart getOrThrow(String cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));
    }

    private CartItem findItemOrThrow(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product with id '" + productId + "' is not in cart '" + cart.getId() + "'"));
    }

    private Cart emptyTransientCart(String cartId) {
        Cart cart = new Cart(cartId);
        cart.setTtlSeconds(ttlSeconds);
        return cart;
    }
}
