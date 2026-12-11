package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.order.OrderStatus;

/** <b>State — Concrete State:</b> a new order. It can start being prepared, or be cancelled. */
public final class PlacedState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.PLACED;
    }

    @Override
    public OrderStatus startPreparing() {
        return OrderStatus.PREPARING;
    }

    @Override
    public OrderStatus cancel() {
        return OrderStatus.CANCELLED;
    }
}
