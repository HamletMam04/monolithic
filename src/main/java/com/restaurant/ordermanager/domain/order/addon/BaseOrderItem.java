package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.domain.menu.MenuItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * <b>Design pattern: Decorator — the Concrete Component.</b>
 * A menu item with no add-ons; it is always the innermost object of a decorator chain.
 */
public final class BaseOrderItem implements OrderItemComponent {

    private final MenuItem menuItem;

    public BaseOrderItem(MenuItem menuItem) {
        this.menuItem = Objects.requireNonNull(menuItem, "menuItem");
    }

    @Override
    public MenuItem menuItem() {
        return menuItem;
    }

    @Override
    public String description() {
        return menuItem.getName();
    }

    @Override
    public BigDecimal unitPrice() {
        return menuItem.getBasePrice();
    }

    @Override
    public List<AddOn> addOns() {
        return List.of();
    }
}
