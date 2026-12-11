package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.repository.OrderRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <b>Repository pattern — implementation.</b> Implements the domain's {@link OrderRepository}
 * by delegating to Spring Data JPA (an Adapter between the domain interface and the framework).
 * Swapping JPA for another store would only touch this package.
 */
@Repository
public class JpaOrderRepository implements OrderRepository {

    private final SpringDataOrderJpaRepository jpa;

    public JpaOrderRepository(SpringDataOrderJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Order save(Order order) {
        return jpa.save(order);
    }

    @Override
    public Optional<Order> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public List<Order> findAll() {
        return jpa.findAllByOrderByIdDesc();
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        return jpa.findByStatusOrderByIdDesc(status);
    }
}
