package com.shopflow.user.entity;

/**
 * Application-level roles. Encoded into the JWT "role" claim so downstream
 * services (order-service, etc.) can authorize without calling back here.
 */
public enum Role {
    CUSTOMER,
    ADMIN
}
