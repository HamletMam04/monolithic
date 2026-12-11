package com.restaurant.ordermanager;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.menu.MenuItemFactory;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderBuilder;
import com.restaurant.ordermanager.domain.order.OrderLine;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.order.addon.BaseOrderItem;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

/**
 * Shared test fixtures. Menu items are created through the real {@link MenuItemFactory}, the
 * same way production code creates them.
 *
 * <p>Entities normally get their id from the database. Unit tests have no database, so
 * {@link ReflectionTestUtils} sets the private {@code id} field directly. This is a test-only shortcut.
 */
public final class TestData {

    private static final MenuItemFactory FACTORY = new MenuItemFactory();

    private TestData() {
    }

    public static MenuItem burger() {
        return withId(FACTORY.create(MenuCategory.MAIN, "Burger", new BigDecimal("9.00")), 1L);
    }

    public static MenuItem pizza() {
        return withId(FACTORY.create(MenuCategory.MAIN, "Margherita Pizza", new BigDecimal("11.00")), 2L);
    }

    public static MenuItem cola() {
        return withId(FACTORY.create(MenuCategory.DRINK, "Cola", new BigDecimal("2.50")), 4L);
    }

    public static MenuItem tiramisu() {
        return withId(FACTORY.create(MenuCategory.DESSERT, "Tiramisu", new BigDecimal("6.00")), 7L);
    }

    /** One order line: {@code quantity} x {@code item} with the given add-ons applied in order. */
    public static OrderLine line(MenuItem item, int quantity, AddOn... addOns) {
        OrderItemComponent component = new BaseOrderItem(item);
        for (AddOn addOn : addOns) {
            component = addOn.decorate(component);
        }
        return new OrderLine(component, quantity);
    }

    /** A valid PLACED order: table 5, one burger, standard pricing, with the given id. */
    public static Order placedOrder(Long id) {
        Order order = new OrderBuilder().table(5).line(new BaseOrderItem(burger()), 1).build();
        return withId(order, id);
    }

    public static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
