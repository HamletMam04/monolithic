package com.restaurant.ordermanager.domain.exception;

import com.restaurant.ordermanager.domain.order.OrderStatus;

/**
 * Thrown by the State pattern when an action is not allowed in the order's current status,
 * e.g. serving an order that is still PLACED (HTTP 409 Conflict).
 */
public class InvalidStateTransitionException extends RuntimeException {

    private final OrderStatus currentStatus;
    private final String action;

    public InvalidStateTransitionException(OrderStatus currentStatus, String action) {
        super("Cannot " + action + " an order in status " + currentStatus);
        this.currentStatus = currentStatus;
        this.action = action;
    }

    public OrderStatus getCurrentStatus() {
        return currentStatus;
    }

    public String getAction() {
        return action;
    }
}
