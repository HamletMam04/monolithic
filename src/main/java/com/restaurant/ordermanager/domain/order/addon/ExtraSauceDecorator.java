package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.domain.Money;

import java.math.BigDecimal;

/** <b>Decorator — Concrete Decorator:</b> adds EXTRA_SAUCE for +0.75. */
public final class ExtraSauceDecorator extends AddOnDecorator {

    private static final BigDecimal EXTRA_PRICE = Money.of("0.75");

    public ExtraSauceDecorator(OrderItemComponent wrapped) {
        super(wrapped);
    }

    @Override
    protected AddOn addOn() {
        return AddOn.EXTRA_SAUCE;
    }

    @Override
    protected BigDecimal extraPrice() {
        return EXTRA_PRICE;
    }
}
