package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.Money;
import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <b>Strategy — Concrete Strategy:</b> no discount. It implements {@link PricingStrategy}
 * directly: it has no rate, so the percentage template would add nothing.
 */
@Component
public class StandardPricing implements PricingStrategy {

    @Override
    public PricingType type() {
        return PricingType.STANDARD;
    }

    @Override
    public PricingResult calculate(List<OrderLine> lines) {
        return PricingResult.of(PricingStrategy.subtotalOf(lines), Money.ZERO);
    }
}
