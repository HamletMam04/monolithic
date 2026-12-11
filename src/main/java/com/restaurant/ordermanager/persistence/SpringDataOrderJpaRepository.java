package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data interface: Spring generates the implementation at start-up, deriving the SQL from
 * the method names ({@code findByStatusOrderByIdDesc} = WHERE status = ? ORDER BY id DESC).
 * Only {@link JpaOrderRepository} uses it; the rest of the application never sees it.
 *
 * <p>{@code @EntityGraph} (refactoring R6) tells Hibernate to load the order, its lines and their
 * add-ons in <b>one</b> SQL query with joins. In v1 the lines were EAGER, which costs one extra
 * query per order: listing 100 orders ran 101 queries; now it runs 1.
 */
interface SpringDataOrderJpaRepository extends JpaRepository<Order, Long> {

    @Override
    @EntityGraph(attributePaths = {"lines", "lines.addOns"})
    Optional<Order> findById(Long id);

    @EntityGraph(attributePaths = {"lines", "lines.addOns"})
    List<Order> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"lines", "lines.addOns"})
    List<Order> findByStatusOrderByIdDesc(OrderStatus status);
}
