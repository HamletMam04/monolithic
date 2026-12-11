package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data interface: Spring generates the implementation at start-up, deriving the SQL from
 * the method names ({@code findByStatusOrderByIdDesc} = WHERE status = ? ORDER BY id DESC).
 * Only {@link JpaOrderRepository} uses it; the rest of the application never sees it.
 */
interface SpringDataOrderJpaRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByOrderByIdDesc();

    List<Order> findByStatusOrderByIdDesc(OrderStatus status);
}
