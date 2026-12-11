package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.Money;
import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 20 % off drinks only; food is full price. */
@Component
public class HappyHourPricing extends PercentageDiscountPricing {

    @Override
    public PricingType type() {
        return PricingType.HAPPY_HOUR;
    }

    @Override
    protected BigDecimal rate() {
        return new BigDecimal("0.20");
    }

    /** Only the drink lines are discounted. */
    @Override
    protected BigDecimal discountableAmount(List<OrderLine> lines, BigDecimal subtotal) {
        return Money.sum(lines.stream()
                .filter(line -> line.getCategory() == MenuCategory.DRINK)
                .map(OrderLine::lineTotal));
    }
}
