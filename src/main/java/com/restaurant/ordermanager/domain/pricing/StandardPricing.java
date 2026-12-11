package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> no discount. */
@Component
public class StandardPricing implements PricingStrategy {

    @Override
    public PricingType type() {
        return PricingType.STANDARD;
    }

    @Override
    public PricingResult calculate(List<OrderLine> lines) {
        return PricingResult.of(PricingStrategy.subtotalOf(lines), BigDecimal.ZERO);
    }
}
