package com.restaurant.ordermanager.domain.order.addon;

import java.math.BigDecimal;

/** <b>Decorator — Concrete Decorator:</b> adds LARGE_SIZE for +2.00. */
public final class LargeSizeDecorator extends AddOnDecorator {

    private static final BigDecimal EXTRA_PRICE = new BigDecimal("2.00");

    public LargeSizeDecorator(OrderItemComponent wrapped) {
        super(wrapped);
    }

    @Override
    protected AddOn addOn() {
        return AddOn.LARGE_SIZE;
    }

    @Override
    protected BigDecimal extraPrice() {
        return EXTRA_PRICE;
    }
}
