package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 15 % off when the subtotal is at least 100.00; otherwise no discount. */
@Component
public class BulkOrderPricing implements PricingStrategy {

    static final BigDecimal THRESHOLD = new BigDecimal("100.00");
    private static final BigDecimal BULK_RATE = new BigDecimal("0.15");

    @Override
    public PricingType type() {
        return PricingType.BULK;
    }

    @Override
    public PricingResult calculate(List<OrderLine> lines) {
        BigDecimal subtotal = PricingStrategy.subtotalOf(lines);
        BigDecimal discount = subtotal.compareTo(THRESHOLD) >= 0
                ? subtotal.multiply(BULK_RATE)
                : BigDecimal.ZERO;
        return PricingResult.of(subtotal, discount);
    }
}
