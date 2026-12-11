package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.Money;

import java.math.BigDecimal;

/**
 * The output of a pricing strategy. A {@code record} is an immutable data class: Java generates
 * the constructor, getters ({@code subtotal()}, ...), {@code equals}, {@code hashCode} and
 * {@code toString}.
 */
public record PricingResult(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {

    /** Rounds both inputs to cents (NFR-5) and derives total = subtotal - discount. */
    public static PricingResult of(BigDecimal subtotal, BigDecimal discount) {
        BigDecimal s = Money.of(subtotal);
        BigDecimal d = Money.of(discount);
        return new PricingResult(s, d, s.subtract(d));
    }
}
