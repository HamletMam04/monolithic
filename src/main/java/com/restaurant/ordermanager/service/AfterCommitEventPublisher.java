package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.notification.OrderEventPublisher;
import com.restaurant.ordermanager.domain.notification.OrderStatusChangedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Delays notifications until the database transaction has <b>committed</b>. Added in the
 * refactoring (R1).
 *
 * <p><b>The v1 problem:</b> {@code OrderService} called {@link OrderEventPublisher#publish} inside
 * the transaction. A status change is written to the database only at commit. If the commit then
 * failed, the customer had already been told "your order is ready" and the kitchen display had
 * already changed, but the database still said PREPARING.
 *
 * <p><b>Now:</b> inside a transaction, the event is handed to Spring's
 * {@link TransactionSynchronizationManager}, which calls {@link TransactionSynchronization#afterCommit()}
 * only if the commit succeeds. After a rollback the event is dropped. Outside a transaction the
 * event is published immediately.
 *
 * <p>The Observer subject ({@link OrderEventPublisher}) is unchanged and still knows nothing about
 * transactions. Transaction timing is a service-layer concern, so it lives here.
 */
@Component
public class AfterCommitEventPublisher {

    private final OrderEventPublisher publisher;

    public AfterCommitEventPublisher(OrderEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publish(OrderStatusChangedEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publisher.publish(event);
                }
            });
        } else {
            publisher.publish(event);
        }
    }
}
