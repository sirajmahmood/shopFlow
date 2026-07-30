package com.shopflow.cart.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Shopping cart keyed by userId (authenticated) or a guest sessionId.
 * Stored as a Redis hash under key "cart:{id}" with a sliding 7-day TTL,
 * refreshed on every mutation.
 */
@RedisHash("cart")
public class Cart implements Serializable {

    @Id
    private String id;

    private List<CartItem> items = new ArrayList<>();

    private Instant createdAt;

    private Instant updatedAt;

    @TimeToLive
    private Long ttlSeconds;

    public Cart() {
    }

    public Cart(String id) {
        this.id = id;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public void setItems(List<CartItem> items) {
        this.items = items;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getTtlSeconds() {
        return ttlSeconds;
    }

    public void setTtlSeconds(Long ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
