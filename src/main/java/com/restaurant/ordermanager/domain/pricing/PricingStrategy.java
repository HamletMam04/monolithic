package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;

import java.math.BigDecimal;
import java.util.List;

/**
 * <b>Design pattern: Strategy — the Strategy interface.</b>
 *
 * <p>A family of interchangeable discount algorithms. The order is priced by whichever strategy
 * the waiter chose; the code that uses the strategy ({@code OrderBuilder}) does not know or care
 * which one it is. Adding a promotion = adding one class, without touching existing code
 * (Open/Closed Principle).
 */
public interface PricingStrategy {

    /** Which {@link PricingType} this strategy implements (used by the resolver). */
    PricingType type();

    /** Calculates subtotal, discount and total for the given lines. */
    PricingResult calculate(List<OrderLine> lines);

    /** Shared helper: sum of all line totals. */
    static BigDecimal subtotalOf(List<OrderLine> lines) {
        return lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
