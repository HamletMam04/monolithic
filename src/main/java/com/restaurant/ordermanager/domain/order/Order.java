package com.restaurant.ordermanager.domain.order;

import com.restaurant.ordermanager.domain.order.state.OrderState;
import com.restaurant.ordermanager.domain.order.state.OrderStates;
import com.restaurant.ordermanager.domain.pricing.PricingResult;
import com.restaurant.ordermanager.domain.pricing.PricingType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A customer's order — the aggregate root: its {@link OrderLine}s are saved and loaded with it.
 *
 * <p><b>Role in the State pattern: the Context.</b> The order only stores its {@link OrderStatus};
 * each lifecycle method asks the matching {@link OrderState} object what the next status is. The
 * state object throws if the action is not allowed, so this class contains no
 * {@code if (status == ...)} checks at all.
 *
 * <p>Orders are created only by {@link OrderBuilder} (the constructor is package-private).
 * The table is named {@code orders} because {@code ORDER} is a reserved SQL word.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String orderNumber;

    @Column(nullable = false)
    private int tableNumber;

    private String customerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PricingType pricingType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /**
     * cascade = ALL: saving/deleting the order saves/deletes its lines.
     * LAZY: Hibernate does not load lines on its own. The repository queries load them together
     * with the order in one SQL join ({@code @EntityGraph} in the persistence layer). v1 used EAGER,
     * which cost one extra query per order (the "N+1 problem", fixed in refactoring R6).
     * {@code @OrderColumn} keeps the lines in the order the waiter entered them.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @OrderColumn(name = "line_position")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
        // for JPA
    }

    /** Called only by {@link OrderBuilder}, after it has validated everything. */
    Order(String orderNumber, int tableNumber, String customerName, PricingType pricingType,
          List<OrderLine> lines, PricingResult pricing) {
        this.orderNumber = orderNumber;
        this.tableNumber = tableNumber;
        this.customerName = customerName;
        this.pricingType = pricingType;
        this.lines = new ArrayList<>(lines);
        this.subtotal = pricing.subtotal();
        this.discount = pricing.discount();
        this.total = pricing.total();
        this.status = OrderStatus.PLACED;      // FR-12: every order starts as PLACED
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    // ---- State pattern: delegate each action to the current state object ----------------------

    public void startPreparing() {
        moveTo(currentState().startPreparing());
    }

    public void markReady() {
        moveTo(currentState().markReady());
    }

    public void serve() {
        moveTo(currentState().serve());
    }

    public void cancel() {
        moveTo(currentState().cancel());
    }

    private OrderState currentState() {
        return OrderStates.of(status);
    }

    private void moveTo(OrderStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    // ---- getters ------------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public PricingType getPricingType() {
        return pricingType;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /** Read-only view: lines can only be set through the builder. */
    public List<OrderLine> getLines() {
        return Collections.unmodifiableList(lines);
    }
}
