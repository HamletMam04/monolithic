package com.restaurant.ordermanager.domain.notification;

import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Observer pattern: the subject notifies every subscribed observer. The observers are Mockito
 * mocks: fake objects that record how they were called, so {@code verify(...)} can check it.
 */
@ExtendWith(MockitoExtension.class)
class OrderEventPublisherTest {

    @Mock
    private OrderStatusListener kitchen;
    @Mock
    private OrderStatusListener customer;

    private final OrderStatusChangedEvent event = new OrderStatusChangedEvent(
            1L, "ORD-0001", 5, OrderStatus.PLACED, OrderStatus.PREPARING, Instant.now());

    @Test
    @DisplayName("listeners passed to the constructor are subscribed and notified in order")
    void notifiesAllListeners() {
        OrderEventPublisher publisher = new OrderEventPublisher(List.of(kitchen, customer));

        publisher.publish(event);

        InOrder order = inOrder(kitchen, customer);
        order.verify(kitchen).onStatusChanged(event);
        order.verify(customer).onStatusChanged(event);
    }

    @Test
    void unsubscribedListenerIsNotNotified() {
        OrderEventPublisher publisher = new OrderEventPublisher(List.of(kitchen, customer));

        publisher.unsubscribe(kitchen);
        publisher.publish(event);

        verify(kitchen, never()).onStatusChanged(event);
        verify(customer).onStatusChanged(event);
    }

    @Test
    void subscribingTwiceDoesNotNotifyTwice() {
        OrderEventPublisher publisher = new OrderEventPublisher(List.of());
        publisher.subscribe(kitchen);
        publisher.subscribe(kitchen);

        publisher.publish(event);

        verify(kitchen, times(1)).onStatusChanged(event);
        assertThat(publisher.listeners()).containsExactly(kitchen);
    }

    @Test
    @DisplayName("a failing listener does not stop the others")
    void failingListenerIsIsolated() {
        doThrow(new RuntimeException("SMS gateway down")).when(kitchen).onStatusChanged(event);
        OrderEventPublisher publisher = new OrderEventPublisher(List.of(kitchen, customer));

        publisher.publish(event);   // must not throw

        verify(customer).onStatusChanged(event);
    }
}
