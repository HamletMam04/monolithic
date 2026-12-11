package com.restaurant.ordermanager.domain.pricing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingStrategyResolverTest {

    private final PricingStrategyResolver resolver = new PricingStrategyResolver(List.of(
            new StandardPricing(), new HappyHourPricing(), new LoyaltyPricing(), new BulkOrderPricing()));

    @ParameterizedTest
    @EnumSource(PricingType.class)
    void resolvesEveryType(PricingType type) {
        assertThat(resolver.resolve(type).type()).isEqualTo(type);
    }

    @Test
    void nullMeansStandard() {
        assertThat(resolver.resolve(null)).isInstanceOf(StandardPricing.class);
    }

    @Test
    void missingStrategyIsAConfigurationError() {
        PricingStrategyResolver incomplete = new PricingStrategyResolver(List.of(new StandardPricing()));

        assertThatThrownBy(() -> incomplete.resolve(PricingType.BULK))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BULK");
    }
}
