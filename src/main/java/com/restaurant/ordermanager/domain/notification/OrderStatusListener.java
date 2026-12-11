package com.restaurant.ordermanager.domain.notification;

/**
 * <b>Design pattern: Observer — the Observer interface.</b>
 * Anything that wants to react when an order is placed or changes status implements this.
 */
public interface OrderStatusListener {

    void onStatusChanged(OrderStatusChangedEvent event);
}
