package com.restaurant.ordermanager.domain.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * <b>Observer — Concrete Observer:</b> writes every status change to the application log (NFR-8),
 * so managers can trace an order's history.
 */
@Component
public class AuditLogListener implements OrderStatusListener {

    private static final Logger log = LoggerFactory.getLogger(AuditLogListener.class);

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        log.info("[AUDIT] order={} id={} table={} {} -> {} at {}",
                event.orderNumber(), event.orderId(), event.tableNumber(),
                event.from() == null ? "NEW" : event.from(), event.to(), event.occurredAt());
    }
}
