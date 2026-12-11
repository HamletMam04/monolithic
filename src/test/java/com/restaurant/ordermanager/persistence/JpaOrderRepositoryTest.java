package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderBuilder;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository test against a real (embedded H2) database. {@code @DataJpaTest} starts only JPA
 * and Spring Data, each test runs in a transaction that is rolled back afterwards, and
 * {@code @Import} adds our adapter class.
 *
 * <p>The main purpose is to guard refactoring R6: Hibernate statistics count the SQL statements,
 * so a return of the N+1 problem would fail this test.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(JpaOrderRepository.class)
class JpaOrderRepositoryTest {

    @Autowired
    private JpaOrderRepository repository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void saveThreeOrdersAndClearTheCache() {
        for (int table = 1; table <= 3; table++) {
            repository.save(new OrderBuilder().table(table)
                    .line(TestData.burger().toOrderItem(List.of(AddOn.EXTRA_CHEESE)), 1)
                    .line(TestData.cola().toOrderItem(List.of()), 2)
                    .build());
        }
        entityManager.flush();
        entityManager.clear();   // forget loaded entities, so the next reads really hit the database
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    @DisplayName("findAll loads 3 orders with their lines and add-ons in ONE query (no N+1)")
    void findAllUsesOneQuery() {
        List<Order> orders = repository.findAll();

        assertThat(orders).hasSize(3);
        orders.forEach(order -> {
            assertThat(Hibernate.isInitialized(order.getLines())).isTrue();
            assertThat(order.getLines()).hasSize(2);
            assertThat(order.getLines().get(0).getAddOns()).containsExactly(AddOn.EXTRA_CHEESE);
        });
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void findAllIsNewestFirst() {
        List<Order> orders = repository.findAll();

        assertThat(orders).extracting(Order::getTableNumber).containsExactly(3, 2, 1);
    }

    @Test
    void findByIdLoadsLinesInOneQuery() {
        Long id = repository.findAll().get(0).getId();
        entityManager.clear();
        statistics.clear();

        Order order = repository.findById(id).orElseThrow();

        assertThat(order.getLines()).hasSize(2);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void findByStatusFilters() {
        Order first = repository.findAll().get(0);
        first.startPreparing();
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByStatus(OrderStatus.PREPARING)).extracting(Order::getId).containsExactly(first.getId());
        assertThat(repository.findByStatus(OrderStatus.PLACED)).hasSize(2);
    }
}
