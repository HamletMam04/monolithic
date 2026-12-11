package com.restaurant.ordermanager.domain.notification;

import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>Observer — Concrete Observer:</b> simulates the screen in the kitchen. It shows the orders
 * the kitchen still has to work on (PLACED or PREPARING) and removes them once they are ready,
 * served or cancelled.
 */
@Component
public class KitchenDisplayListener implements OrderStatusListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenDisplayListener.class);

    private final Set<String> activeOrders = ConcurrentHashMap.newKeySet();

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        if (event.to() == OrderStatus.PLACED || event.to() == OrderStatus.PREPARING) {
            activeOrders.add(event.orderNumber());
        } else {
            activeOrders.remove(event.orderNumber());
        }
        log.info("[KITCHEN] {} (table {}) -> {}", event.orderNumber(), event.tableNumber(), event.to());
    }

    /** Sorted copy of the order numbers currently on the kitchen screen. */
    public Set<String> activeOrders() {
        return new TreeSet<>(activeOrders);
    }
}
