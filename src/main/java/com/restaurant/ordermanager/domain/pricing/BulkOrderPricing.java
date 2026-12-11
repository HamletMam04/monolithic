package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.Money;
import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 15 % off when the subtotal is at least 100.00; otherwise no discount. */
@Component
public class BulkOrderPricing extends PercentageDiscountPricing {

    static final BigDecimal THRESHOLD = Money.of("100.00");

    @Override
    public PricingType type() {
        return PricingType.BULK;
    }

    @Override
    protected BigDecimal rate() {
        return new BigDecimal("0.15");
    }

    /** The whole subtotal once it reaches the threshold (inclusive), otherwise nothing. */
    @Override
    protected BigDecimal discountableAmount(List<OrderLine> lines, BigDecimal subtotal) {
        return subtotal.compareTo(THRESHOLD) >= 0 ? subtotal : Money.ZERO;
    }
}
