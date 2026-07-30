package com.shopflow.cart.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * A single line item within a Cart. Nested inside Cart's Redis hash (not a
 * standalone @RedisHash entity) since items have no independent lifecycle.
 */
public class CartItem implements Serializable {

    private Long productId;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPriceSnapshot;
    private String currency;

    public CartItem() {
    }

    public CartItem(Long productId, String productName, Integer quantity, BigDecimal unitPriceSnapshot, String currency) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPriceSnapshot = unitPriceSnapshot;
        this.currency = currency;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) {
        this.unitPriceSnapshot = unitPriceSnapshot;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal lineTotal() {
        if (unitPriceSnapshot == null || quantity == null) {
            return BigDecimal.ZERO;
        }
        return unitPriceSnapshot.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CartItem cartItem)) return false;
        return Objects.equals(productId, cartItem.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId);
    }
}
