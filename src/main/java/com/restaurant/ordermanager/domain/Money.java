package com.restaurant.ordermanager.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.stream.Stream;

/**
 * The application's single money rule (NFR-5): amounts are {@link BigDecimal} with
 * {@value #SCALE} decimals, rounded {@link RoundingMode#HALF_UP}.
 *
 * <p>Added in the refactoring (R2). In v1, {@code setScale(2, RoundingMode.HALF_UP)} was copied
 * into the factory, the pricing result and every strategy. Changing the rule (for example, to
 * banker's rounding) meant finding every copy. Now there is one place to change.
 */
public final class Money {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private Money() {
        // static helpers only
    }

    /** Rounds an amount to cents. */
    public static BigDecimal of(BigDecimal amount) {
        return amount.setScale(SCALE, ROUNDING);
    }

    /** Parses and rounds an amount, e.g. {@code Money.of("1.50")}. */
    public static BigDecimal of(String amount) {
        return of(new BigDecimal(amount));
    }

    /** {@code amount x rate}, rounded to cents, e.g. 10 % of 6.75 = 0.675 -> 0.68. */
    public static BigDecimal percentage(BigDecimal amount, BigDecimal rate) {
        return of(amount.multiply(rate));
    }

    /** Sum of the amounts, rounded to cents (0.00 for an empty stream). */
    public static BigDecimal sum(Stream<BigDecimal> amounts) {
        return of(amounts.reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
