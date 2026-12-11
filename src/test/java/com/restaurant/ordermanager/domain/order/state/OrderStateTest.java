package com.restaurant.ordermanager.domain.order.state;

import com.restaurant.ordermanager.domain.exception.InvalidStateTransitionException;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * State pattern: tests every cell of the transition table in docs/uml/state-diagram.md
 * (5 states x 4 actions = 20 cases). "REJECTED" means the state must throw.
 */
class OrderStateTest {

    @ParameterizedTest(name = "{0} + {1} -> {2}")
    @CsvSource({
            "PLACED,    startPreparing, PREPARING",
            "PLACED,    markReady,      REJECTED",
            "PLACED,    serve,          REJECTED",
            "PLACED,    cancel,         CANCELLED",
            "PREPARING, startPreparing, REJECTED",
            "PREPARING, markReady,      READY",
            "PREPARING, serve,          REJECTED",
            "PREPARING, cancel,         CANCELLED",
            "READY,     startPreparing, REJECTED",
            "READY,     markReady,      REJECTED",
            "READY,     serve,          SERVED",
            "READY,     cancel,         REJECTED",
            "SERVED,    startPreparing, REJECTED",
            "SERVED,    markReady,      REJECTED",
            "SERVED,    serve,          REJECTED",
            "SERVED,    cancel,         REJECTED",
            "CANCELLED, startPreparing, REJECTED",
            "CANCELLED, markReady,      REJECTED",
            "CANCELLED, serve,          REJECTED",
            "CANCELLED, cancel,         REJECTED"
    })
    void transitionTable(OrderStatus current, String action, String expected) {
        OrderState state = OrderStates.of(current);
        Function<OrderState, OrderStatus> transition = actionFor(action);

        if (expected.equals("REJECTED")) {
            assertThatThrownBy(() -> transition.apply(state))
                    .isInstanceOf(InvalidStateTransitionException.class)
                    .hasMessageContaining(current.name());
        } else {
            assertThat(transition.apply(state)).isEqualTo(OrderStatus.valueOf(expected));
        }
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void everyStatusHasAMatchingState(OrderStatus status) {
        assertThat(OrderStates.of(status).status()).isEqualTo(status);
    }

    @Test
    void rejectionCarriesStatusAndAction() {
        assertThatThrownBy(() -> OrderStates.of(OrderStatus.READY).cancel())
                .isInstanceOfSatisfying(InvalidStateTransitionException.class, e -> {
                    assertThat(e.getCurrentStatus()).isEqualTo(OrderStatus.READY);
                    assertThat(e.getAction()).isEqualTo("cancel");
                    assertThat(e.getMessage()).isEqualTo("Cannot cancel an order in status READY");
                });
    }

    private static Function<OrderState, OrderStatus> actionFor(String action) {
        return switch (action) {
            case "startPreparing" -> OrderState::startPreparing;
            case "markReady" -> OrderState::markReady;
            case "serve" -> OrderState::serve;
            case "cancel" -> OrderState::cancel;
            default -> throw new IllegalArgumentException(action);
        };
    }
}
