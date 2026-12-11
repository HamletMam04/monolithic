package com.restaurant.ordermanager.domain.order;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The Order as State-pattern context: it delegates to its state and updates itself. */
class OrderTest {

    @Test
    @DisplayName("happy path PLACED -> PREPARING -> READY -> SERVED")
    void fullLifecycle() {
        Order order = TestData.placedOrder(1L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);

        order.startPreparing();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        order.markReady();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        order.serve();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SERVED);
    }

    @Test
    void cancelWhilePreparing() {
        Order order = TestData.placedOrder(1L);
        order.startPreparing();

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("a successful transition updates updatedAt but not createdAt")
    void transitionUpdatesTimestamp() throws InterruptedException {
        Order order = TestData.placedOrder(1L);
        Instant created = order.getCreatedAt();
        Thread.sleep(5);

        order.startPreparing();

        assertThat(order.getCreatedAt()).isEqualTo(created);
        assertThat(order.getUpdatedAt()).isAfter(created);
    }

    @Test
    @DisplayName("an illegal transition throws and leaves the order unchanged")
    void illegalTransitionLeavesOrderUnchanged() {
        Order order = TestData.placedOrder(1L);
        Instant updatedBefore = order.getUpdatedAt();

        assertThatThrownBy(order::serve).isInstanceOf(InvalidStateTransitionException.class);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getUpdatedAt()).isEqualTo(updatedBefore);
    }

    @Test
    void linesAreReadOnly() {
        Order order = TestData.placedOrder(1L);

        assertThatThrownBy(() -> order.getLines().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
