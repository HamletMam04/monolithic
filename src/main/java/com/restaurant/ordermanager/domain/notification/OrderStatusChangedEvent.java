package com.restaurant.ordermanager.domain.notification;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;

import java.time.Instant;

/**
 * The message the Subject sends to every Observer. It is an immutable snapshot, so a listener
 * cannot change the order it is told about.
 *
 * @param from the previous status, or {@code null} when the order was just placed
 * @param to   the new status
 */
public record OrderStatusChangedEvent(
        Long orderId,
        String orderNumber,
        int tableNumber,
        OrderStatus from,
        OrderStatus to,
        Instant occurredAt) {

    /** Event for a newly placed order (there is no previous status). */
    public static OrderStatusChangedEvent placed(Order order) {
        return transition(order, null);
    }

    /** Event for an order that moved from {@code from} to its current status. */
    public static OrderStatusChangedEvent transition(Order order, OrderStatus from) {
        return new OrderStatusChangedEvent(order.getId(), order.getOrderNumber(),
                order.getTableNumber(), from, order.getStatus(), Instant.now());
    }
}
