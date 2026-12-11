package com.restaurant.ordermanager.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Refactoring R2: the one money rule, two decimals, HALF_UP. */
class MoneyTest {

    @Test
    void roundsHalfUpToTwoDecimals() {
        assertThat(Money.of(new BigDecimal("0.675"))).isEqualTo(new BigDecimal("0.68"));
        assertThat(Money.of(new BigDecimal("0.674"))).isEqualTo(new BigDecimal("0.67"));
        assertThat(Money.of("5")).isEqualTo(new BigDecimal("5.00"));
    }

    @Test
    void percentage() {
        assertThat(Money.percentage(new BigDecimal("6.75"), new BigDecimal("0.10"))).isEqualTo(new BigDecimal("0.68"));
    }

    @Test
    void sum() {
        assertThat(Money.sum(Stream.of(new BigDecimal("1.10"), new BigDecimal("2.205")))).isEqualTo(new BigDecimal("3.31"));
        assertThat(Money.sum(Stream.empty())).isEqualTo(Money.ZERO);
    }
}
