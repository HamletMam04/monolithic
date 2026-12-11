package com.restaurant.ordermanager.domain.notification;

import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/** The concrete observers react to events in their own way. */
class ConcreteListenersTest {

    private static OrderStatusChangedEvent event(OrderStatus from, OrderStatus to) {
        return new OrderStatusChangedEvent(7L, "ORD-0007", 3, from, to, Instant.now());
    }

    @Nested
    class CustomerNotifications {

        private final NotificationLog log = new NotificationLog();
        private final CustomerNotificationListener listener = new CustomerNotificationListener(log);

        @Test
        void recordsOneMessagePerEventInOrder() {
            listener.onStatusChanged(event(null, OrderStatus.PLACED));
            listener.onStatusChanged(event(OrderStatus.PLACED, OrderStatus.PREPARING));
            listener.onStatusChanged(event(OrderStatus.PREPARING, OrderStatus.READY));

            assertThat(log.forOrder(7L)).containsExactly(
                    "Order ORD-0007 received for table 3",
                    "Order ORD-0007 is being prepared",
                    "Order ORD-0007 is ready");
        }

        @Test
        void cancelledAndServedMessages() {
            listener.onStatusChanged(event(OrderStatus.READY, OrderStatus.SERVED));
            listener.onStatusChanged(event(OrderStatus.PLACED, OrderStatus.CANCELLED));

            assertThat(log.forOrder(7L)).containsExactly(
                    "Order ORD-0007 has been served. Enjoy your meal!",
                    "Order ORD-0007 has been cancelled");
        }

        @Test
        void unknownOrderHasNoMessages() {
            assertThat(log.forOrder(999L)).isEmpty();
        }
    }

    @Nested
    class KitchenDisplay {

        private final KitchenDisplayListener kitchen = new KitchenDisplayListener();

        @Test
        void showsOrdersUntilTheyAreReady() {
            kitchen.onStatusChanged(event(null, OrderStatus.PLACED));
            assertThat(kitchen.activeOrders()).containsExactly("ORD-0007");

            kitchen.onStatusChanged(event(OrderStatus.PLACED, OrderStatus.PREPARING));
            assertThat(kitchen.activeOrders()).containsExactly("ORD-0007");

            kitchen.onStatusChanged(event(OrderStatus.PREPARING, OrderStatus.READY));
            assertThat(kitchen.activeOrders()).isEmpty();
        }

        @Test
        void cancelledOrderLeavesTheDisplay() {
            kitchen.onStatusChanged(event(null, OrderStatus.PLACED));
            kitchen.onStatusChanged(event(OrderStatus.PLACED, OrderStatus.CANCELLED));

            assertThat(kitchen.activeOrders()).isEmpty();
        }
    }

    @Test
    void auditLogAcceptsEveryEvent() {
        AuditLogListener audit = new AuditLogListener();

        assertThatCode(() -> {
            audit.onStatusChanged(event(null, OrderStatus.PLACED));
            audit.onStatusChanged(event(OrderStatus.READY, OrderStatus.SERVED));
        }).doesNotThrowAnyException();
    }
}
