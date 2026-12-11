package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.notification.OrderEventPublisher;
import com.restaurant.ordermanager.domain.notification.OrderStatusChangedEvent;
import com.restaurant.ordermanager.domain.notification.OrderStatusListener;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Refactoring R1, tested with <b>real</b> Spring transactions (not mocks), because what matters
 * is exactly when Spring calls back.
 *
 * <p>{@link TransactionTemplate} opens a transaction around a lambda; calling
 * {@code status.setRollbackOnly()} makes it roll back instead of commit. The test uses its own
 * database name so it cannot interfere with the Cucumber scenarios.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:after-commit-test;DB_CLOSE_DELAY=-1")
class AfterCommitEventPublisherTest {

    @Autowired
    private AfterCommitEventPublisher afterCommitPublisher;
    @Autowired
    private OrderEventPublisher orderEventPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private final List<OrderStatusChangedEvent> received = new CopyOnWriteArrayList<>();
    private final OrderStatusListener recorder = received::add;

    private final OrderStatusChangedEvent event = new OrderStatusChangedEvent(
            1L, "ORD-TEST", 1, OrderStatus.PREPARING, OrderStatus.READY, Instant.now());

    @BeforeEach
    void subscribe() {
        orderEventPublisher.subscribe(recorder);
    }

    @AfterEach
    void unsubscribe() {
        orderEventPublisher.unsubscribe(recorder);
    }

    @Test
    @DisplayName("inside a transaction: nobody is notified until the commit succeeds")
    void publishesOnlyAfterCommit() {
        transactionTemplate.executeWithoutResult(status -> {
            afterCommitPublisher.publish(event);
            assertThat(received).as("still inside the transaction").isEmpty();
        });

        assertThat(received).containsExactly(event);
    }

    @Test
    @DisplayName("rolled-back transaction: the event is dropped")
    void dropsEventOnRollback() {
        transactionTemplate.executeWithoutResult(status -> {
            afterCommitPublisher.publish(event);
            status.setRollbackOnly();
        });

        assertThat(received).isEmpty();
    }

    @Test
    @DisplayName("no transaction: the event is published immediately")
    void publishesImmediatelyWithoutTransaction() {
        afterCommitPublisher.publish(event);

        assertThat(received).containsExactly(event);
    }
}
