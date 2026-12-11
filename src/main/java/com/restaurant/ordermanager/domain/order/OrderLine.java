package com.restaurant.ordermanager.domain.order;

import com.restaurant.ordermanager.domain.Money;
import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One line of an order: "2 x Burger + extra cheese at 10.50".
 *
 * <p>The line stores a <b>snapshot</b> of what the decorator chain calculated (description and unit
 * price). If the menu price changes tomorrow, today's orders keep the price that was charged.
 */
@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long menuItemId;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MenuCategory category;

    @Column(nullable = false)
    private int quantity;

    /**
     * Stored in its own table {@code order_line_add_ons}; a Set because an add-on applies once.
     * LAZY, but loaded in the same join as the lines (see {@code Order.lines}).
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "order_line_add_ons", joinColumns = @JoinColumn(name = "order_line_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "add_on", length = 30)
    private Set<AddOn> addOns = new LinkedHashSet<>();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    protected OrderLine() {
        // for JPA
    }

    /** Freezes the result of a (possibly decorated) item into a persistent line. */
    public OrderLine(OrderItemComponent item, int quantity) {
        if (quantity < 1) {
            throw new InvalidOrderException("Quantity must be at least 1");
        }
        this.menuItemId = item.menuItem().getId();
        this.description = item.description();
        this.category = item.menuItem().getCategory();
        this.quantity = quantity;
        this.addOns = new LinkedHashSet<>(item.addOns());
        this.unitPrice = item.unitPrice();
    }

    /** unit price x quantity, in cents. */
    public BigDecimal lineTotal() {
        return Money.of(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    public Long getId() {
        return id;
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public String getDescription() {
        return description;
    }

    public MenuCategory getCategory() {
        return category;
    }

    public int getQuantity() {
        return quantity;
    }

    public Set<AddOn> getAddOns() {
        return Collections.unmodifiableSet(addOns);
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
