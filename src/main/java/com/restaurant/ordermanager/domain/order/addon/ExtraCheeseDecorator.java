package com.restaurant.ordermanager.domain.order.addon;

import java.math.BigDecimal;

/** <b>Decorator — Concrete Decorator:</b> adds EXTRA_CHEESE for +1.50. */
public final class ExtraCheeseDecorator extends AddOnDecorator {

    private static final BigDecimal EXTRA_PRICE = new BigDecimal("1.50");

    public ExtraCheeseDecorator(OrderItemComponent wrapped) {
        super(wrapped);
    }

    @Override
    protected AddOn addOn() {
        return AddOn.EXTRA_CHEESE;
    }

    @Override
    protected BigDecimal extraPrice() {
        return EXTRA_PRICE;
    }
}
