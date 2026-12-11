package com.restaurant.ordermanager.domain.notification;

import org.springframework.stereotype.Component;

/**
 * <b>Observer — Concrete Observer:</b> tells the customer what is happening with their order.
 * Messages are stored in the {@link NotificationLog} instead of being sent by SMS.
 */
@Component
public class CustomerNotificationListener implements OrderStatusListener {

    private final NotificationLog notificationLog;

    public CustomerNotificationListener(NotificationLog notificationLog) {
        this.notificationLog = notificationLog;
    }

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        String number = event.orderNumber();
        String message = switch (event.to()) {
            case PLACED -> "Order " + number + " received for table " + event.tableNumber();
            case PREPARING -> "Order " + number + " is being prepared";
            case READY -> "Order " + number + " is ready";
            case SERVED -> "Order " + number + " has been served. Enjoy your meal!";
            case CANCELLED -> "Order " + number + " has been cancelled";
        };
        notificationLog.add(event.orderId(), message);
    }
}
