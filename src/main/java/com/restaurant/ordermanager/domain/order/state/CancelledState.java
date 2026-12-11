package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.order.OrderStatus;

/** <b>State — Concrete State:</b> final state; every action is rejected by the interface defaults. */
public final class CancelledState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CANCELLED;
    }
}
