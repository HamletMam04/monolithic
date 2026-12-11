package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.Money;
import com.restaurant.ordermanager.domain.order.OrderLine;

import java.math.BigDecimal;
import java.util.List;

/**
 * <b>Design pattern: Template Method.</b> Added in the refactoring (R3).
 *
 * <p>In v1, the three discount strategies each repeated the same algorithm: sum the lines,
 * work out what is discountable, multiply by a rate, round, and build the result. They differed
 * only in the rate and in <i>which</i> amount is discounted. The fixed algorithm now lives here
 * in {@link #calculate} (declared {@code final}, so subclasses cannot change the steps). Subclasses
 * fill in only the two parts that vary:
 * <ul>
 *   <li>{@link #rate()}: the percentage as a fraction (0.10 = 10 %);</li>
 *   <li>{@link #discountableAmount}: the amount the rate applies to.</li>
 * </ul>
 *
 * <p>This complements the Strategy pattern rather than replacing it. Callers still see only
 * {@link PricingStrategy}; the Template Method removes duplication <i>inside</i> the strategy family.
 */
public abstract class PercentageDiscountPricing implements PricingStrategy {

    @Override
    public final PricingResult calculate(List<OrderLine> lines) {
        BigDecimal subtotal = PricingStrategy.subtotalOf(lines);
        BigDecimal discount = Money.percentage(discountableAmount(lines, subtotal), rate());
        return PricingResult.of(subtotal, discount);
    }

    /** The discount rate as a fraction, e.g. 0.20 for 20 %. */
    protected abstract BigDecimal rate();

    /** The part of the order the rate applies to (may be zero). */
    protected abstract BigDecimal discountableAmount(List<OrderLine> lines, BigDecimal subtotal);
}
