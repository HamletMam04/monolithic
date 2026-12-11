package com.restaurant.ordermanager.domain.menu;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Set;

/**
 * A dish or drink on the menu. This is the abstract <b>product</b> of the Factory pattern
 * ({@link MenuItemFactory}); the concrete products are {@link MainDish}, {@link Drink} and
 * {@link Dessert}.
 *
 * <p>JPA mapping: SINGLE_TABLE inheritance stores all subclasses in one {@code menu_items} table;
 * the {@code category} column (MAIN / DRINK / DESSERT) tells Hibernate which subclass to load.
 */
@Entity
@Table(name = "menu_items")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "category", discriminatorType = DiscriminatorType.STRING)
public abstract class MenuItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(nullable = false)
    private boolean available = true;

    /** Required by JPA, which creates entities by reflection. Not for application code. */
    protected MenuItem() {
    }

    /** Only subclasses (and therefore only the factory) can create menu items. */
    protected MenuItem(String name, BigDecimal basePrice) {
        this.name = name;
        this.basePrice = basePrice;
    }

    /** Each subclass states its own category. */
    public abstract MenuCategory getCategory();

    /** Each subclass states which add-ons make sense for it (no extra cheese on a cola). */
    public abstract Set<AddOn> allowedAddOns();

    public boolean allows(AddOn addOn) {
        return allowedAddOns().contains(addOn);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
