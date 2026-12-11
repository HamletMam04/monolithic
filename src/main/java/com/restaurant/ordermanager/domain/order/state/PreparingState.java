package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.order.OrderStatus;

/** <b>State — Concrete State:</b> the kitchen is cooking. It can become ready, or be cancelled. */
public final class PreparingState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.PREPARING;
    }

    @Override
    public OrderStatus markReady() {
        return OrderStatus.READY;
    }

    @Override
    public OrderStatus cancel() {
        return OrderStatus.CANCELLED;
    }
}
