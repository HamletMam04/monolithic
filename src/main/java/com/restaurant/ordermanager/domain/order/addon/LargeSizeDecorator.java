package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.domain.Money;

import java.math.BigDecimal;

/** <b>Decorator — Concrete Decorator:</b> adds LARGE_SIZE for +2.00. */
public final class LargeSizeDecorator extends AddOnDecorator {

    private static final BigDecimal EXTRA_PRICE = Money.of("2.00");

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
