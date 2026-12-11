package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.order.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** <b>Strategy — Concrete Strategy:</b> 20 % off drinks only; food is full price. */
@Component
public class HappyHourPricing implements PricingStrategy {

    private static final BigDecimal DRINK_DISCOUNT_RATE = new BigDecimal("0.20");

    @Override
    public PricingType type() {
        return PricingType.HAPPY_HOUR;
    }

    @Override
    public PricingResult calculate(List<OrderLine> lines) {
        BigDecimal drinksTotal = lines.stream()
                .filter(line -> line.getCategory() == MenuCategory.DRINK)
                .map(OrderLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = drinksTotal.multiply(DRINK_DISCOUNT_RATE);
        return PricingResult.of(PricingStrategy.subtotalOf(lines), discount);
    }
}
