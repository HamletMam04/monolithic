package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.domain.menu.MenuItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <b>Design pattern: Decorator — the abstract Decorator.</b>
 *
 * <p>Wraps another {@link OrderItemComponent} (which may itself be a decorator) and adds one
 * add-on on top of it. Each method forwards to the wrapped object and then adds its own part:
 * the price grows by {@link #extraPrice()}, the description grows by the add-on label.
 *
 * <p>Why Decorator: add-ons combine freely (cheese + sauce + large). Subclassing every
 * combination would need 2^3 = 8 classes per item; with decorators we need one class per add-on.
 */
public abstract class AddOnDecorator implements OrderItemComponent {

    protected final OrderItemComponent wrapped;

    protected AddOnDecorator(OrderItemComponent wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped");
    }

    /** Which add-on this decorator represents. */
    protected abstract AddOn addOn();

    /** How much this add-on adds to the unit price. */
    protected abstract BigDecimal extraPrice();

    @Override
    public MenuItem menuItem() {
        return wrapped.menuItem();
    }

    @Override
    public String description() {
        return wrapped.description() + " + " + addOn().label();
    }

    @Override
    public BigDecimal unitPrice() {
        return wrapped.unitPrice().add(extraPrice());
    }

    @Override
    public List<AddOn> addOns() {
        List<AddOn> result = new ArrayList<>(wrapped.addOns());
        result.add(addOn());
        return List.copyOf(result);
    }
}
