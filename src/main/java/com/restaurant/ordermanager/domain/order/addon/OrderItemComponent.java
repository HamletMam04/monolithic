package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.domain.menu.MenuItem;

import java.math.BigDecimal;
import java.util.List;

/**
 * <b>Design pattern: Decorator — the Component interface.</b>
 *
 * <p>Something that can be put on an order line: a plain menu item ({@link BaseOrderItem}) or a
 * menu item wrapped in any number of add-on decorators ({@link AddOnDecorator}). Callers treat
 * both the same way and just ask for the final description and unit price.
 */
public interface OrderItemComponent {

    /** The menu item at the core of the decorator chain. */
    MenuItem menuItem();

    /** Human-readable description, e.g. "Burger + extra cheese + large". */
    String description();

    /** Price of one unit including all add-ons. */
    BigDecimal unitPrice();

    /** The add-ons applied, in the order they were applied. */
    List<AddOn> addOns();
}
