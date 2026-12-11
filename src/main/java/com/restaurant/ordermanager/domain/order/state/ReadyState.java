package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.order.OrderStatus;

/** <b>State — Concrete State:</b> the food is ready. It can only be served (cooked food is not cancelled). */
public final class ReadyState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.READY;
    }

    @Override
    public OrderStatus serve() {
        return OrderStatus.SERVED;
    }
}
