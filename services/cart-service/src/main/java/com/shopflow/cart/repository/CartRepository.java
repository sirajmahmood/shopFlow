package com.shopflow.cart.repository;

import com.shopflow.cart.entity.Cart;
import org.springframework.data.repository.CrudRepository;

/**
 * Spring Data Redis repository backed by @RedisHash("cart"). Keys are stored
 * as "cart:{id}" with a sliding TTL set on Cart.ttlSeconds at save time.
 */
public interface CartRepository extends CrudRepository<Cart, String> {
}
