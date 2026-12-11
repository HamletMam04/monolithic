package com.restaurant.ordermanager.domain.order;

/**
 * The persisted form of an order's lifecycle position (stored as text in the {@code orders}
 * table). The behaviour for each status lives in the matching State class in
 * {@code domain.order.state}.
 */
public enum OrderStatus {
    PLACED,
    PREPARING,
    READY,
    SERVED,
    CANCELLED
}
