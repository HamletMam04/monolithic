package com.restaurant.ordermanager.domain.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The output of a pricing strategy. A {@code record} is an immutable data class: Java generates
 * the constructor, getters ({@code subtotal()}, ...), {@code equals}, {@code hashCode} and
 * {@code toString}.
 */
public record PricingResult(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {

    /** Rounds both inputs to cents (NFR-5) and derives total = subtotal - discount. */
    public static PricingResult of(BigDecimal subtotal, BigDecimal discount) {
        BigDecimal s = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal d = discount.setScale(2, RoundingMode.HALF_UP);
        return new PricingResult(s, d, s.subtract(d));
    }
}
