package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 10 % off the whole order for loyal customers. */
@Component
public class LoyaltyPricing extends PercentageDiscountPricing {

    @Override
    public PricingType type() {
        return PricingType.LOYALTY;
    }

    @Override
    protected BigDecimal rate() {
        return new BigDecimal("0.10");
    }

    /** Everything is discounted. */
    @Override
    protected BigDecimal discountableAmount(List<OrderLine> lines, BigDecimal subtotal) {
        return subtotal;
    }
}
