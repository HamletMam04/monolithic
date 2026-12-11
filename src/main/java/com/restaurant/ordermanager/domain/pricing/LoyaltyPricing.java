package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 10 % off the whole order for loyal customers. */
@Component
public class LoyaltyPricing implements PricingStrategy {

    private static final BigDecimal LOYALTY_RATE = new BigDecimal("0.10");

    @Override
    public PricingType type() {
        return PricingType.LOYALTY;
    }

    @Override
    public PricingResult calculate(List<OrderLine> lines) {
        BigDecimal subtotal = PricingStrategy.subtotalOf(lines);
        return PricingResult.of(subtotal, subtotal.multiply(LOYALTY_RATE));
    }
}
