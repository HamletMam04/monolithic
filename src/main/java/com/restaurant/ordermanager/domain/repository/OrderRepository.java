package com.restaurant.ordermanager.domain.repository;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;

import java.util.List;
import java.util.Optional;

/**
 * <b>Design pattern: Repository.</b>
 *
 * <p>A collection-like interface for orders, defined by the domain in the domain's own words.
 * The service layer depends only on this interface, not on JPA. The implementation lives in
 * {@code persistence.JpaOrderRepository}. Unit tests mock this small interface instead of
 * Spring's large {@code JpaRepository}.
 */
public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(Long id);

    /** All orders, newest first. */
    List<Order> findAll();

    /** Orders in the given status, newest first. */
    List<Order> findByStatus(OrderStatus status);
}
