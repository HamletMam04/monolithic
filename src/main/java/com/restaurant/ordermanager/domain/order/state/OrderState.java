package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.exception.InvalidStateTransitionException;
import com.restaurant.ordermanager.domain.order.OrderStatus;

/**
 * <b>Design pattern: State — the State interface.</b>
 *
 * <p>One implementation per {@link OrderStatus}. Each action returns the status the order moves
 * to, or throws {@link InvalidStateTransitionException} if the action is not allowed.
 *
 * <p>The default methods reject every action. A concrete state overrides only the actions it
 * allows, so forgetting a rule means "not allowed" (safe), never "silently allowed".
 * The full transition table is in {@code docs/uml/state-diagram.md}.
 */
public interface OrderState {

    /** The status this state object represents. */
    OrderStatus status();

    default OrderStatus startPreparing() {
        throw reject("start preparing");
    }

    default OrderStatus markReady() {
        throw reject("mark ready");
    }

    default OrderStatus serve() {
        throw reject("serve");
    }

    default OrderStatus cancel() {
        throw reject("cancel");
    }

    private InvalidStateTransitionException reject(String action) {
        return new InvalidStateTransitionException(status(), action);
    }
}
