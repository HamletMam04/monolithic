package com.restaurant.ordermanager.domain.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * <b>Design pattern: Observer — the Subject.</b>
 *
 * <p>Keeps a list of {@link OrderStatusListener}s and calls each of them when an event is
 * published. The service that publishes an event does not know who is listening, so new
 * reactions (SMS, e-mail, statistics, ...) can be added without changing the service.
 *
 * <p>Written by hand rather than with Spring's {@code ApplicationEventPublisher} so the pattern is
 * visible. Spring only helps at start-up: it passes in every listener bean, and the constructor
 * subscribes them. {@link #subscribe}/{@link #unsubscribe} remain available, e.g. for tests.
 *
 * <p>{@link CopyOnWriteArrayList} lets listeners be added or removed while another thread is
 * publishing, without a {@code ConcurrentModificationException}.
 */
@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final List<OrderStatusListener> listeners = new CopyOnWriteArrayList<>();

    public OrderEventPublisher(List<OrderStatusListener> initialListeners) {
        initialListeners.forEach(this::subscribe);
    }

    public void subscribe(OrderStatusListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void unsubscribe(OrderStatusListener listener) {
        listeners.remove(listener);
    }

    /**
     * Notifies every listener. A failing listener is logged and skipped, so one broken observer
     * (e.g. a notification service that is down) cannot stop the others or the order itself.
     */
    public void publish(OrderStatusChangedEvent event) {
        for (OrderStatusListener listener : listeners) {
            try {
                listener.onStatusChanged(event);
            } catch (RuntimeException e) {
                log.error("Listener {} failed for order {}", listener.getClass().getSimpleName(),
                        event.orderNumber(), e);
            }
        }
    }

    /** Read-only view, mainly for tests. */
    public List<OrderStatusListener> listeners() {
        return List.copyOf(listeners);
    }
}
