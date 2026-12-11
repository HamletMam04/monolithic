package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.order.OrderStatus;

import java.util.EnumMap;
import java.util.Map;

/**
 * Maps each persisted {@link OrderStatus} to its {@link OrderState} object.
 *
 * <p>State objects hold no data, so one shared instance per status is enough. The database only
 * stores the enum; the behaviour is looked up here whenever an order changes state.
 */
public final class OrderStates {

    private static final Map<OrderStatus, OrderState> STATES = new EnumMap<>(OrderStatus.class);

    static {
        register(new PlacedState());
        register(new PreparingState());
        register(new ReadyState());
        register(new ServedState());
        register(new CancelledState());
    }

    private OrderStates() {
        // static lookup only
    }

    private static void register(OrderState state) {
        STATES.put(state.status(), state);
    }

    public static OrderState of(OrderStatus status) {
        OrderState state = STATES.get(status);
        if (state == null) {
            throw new IllegalStateException("No state registered for status " + status);
        }
        return state;
    }
}
