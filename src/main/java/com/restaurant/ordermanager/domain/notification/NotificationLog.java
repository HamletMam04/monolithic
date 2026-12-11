package com.restaurant.ordermanager.domain.notification;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory record of the customer notifications sent per order (FR-16). Stands in for a real
 * SMS / e-mail gateway so that notifications can be checked through the API and in tests.
 */
@Component
public class NotificationLog {

    private final Map<Long, List<String>> messagesByOrderId = new ConcurrentHashMap<>();

    public void add(Long orderId, String message) {
        messagesByOrderId.computeIfAbsent(orderId, id -> new CopyOnWriteArrayList<>()).add(message);
    }

    public List<String> forOrder(Long orderId) {
        return List.copyOf(messagesByOrderId.getOrDefault(orderId, List.of()));
    }
}
