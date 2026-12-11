package com.restaurant.ordermanager.domain.pricing;

import com.restaurant.ordermanager.domain.order.OrderLine;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.restaurant.ordermanager.TestData.burger;
import static com.restaurant.ordermanager.TestData.cola;
import static com.restaurant.ordermanager.TestData.line;
import static com.restaurant.ordermanager.TestData.pizza;
import static com.restaurant.ordermanager.TestData.tiramisu;
import static org.assertj.core.api.Assertions.assertThat;

/** Strategy pattern: same input, different algorithm, different result. */
class PricingStrategyTest {

    /** 2 x Burger (18.00) + 2 x Cola (5.00) = 23.00 */
    private final List<OrderLine> mixedOrder = List.of(line(burger(), 2), line(cola(), 2));

    private static void assertResult(PricingResult result, String subtotal, String discount, String total) {
        assertThat(result.subtotal()).isEqualByComparingTo(subtotal);
        assertThat(result.discount()).isEqualByComparingTo(discount);
        assertThat(result.total()).isEqualByComparingTo(total);
    }

    @Nested
    class Standard {
        @Test
        void noDiscount() {
            assertResult(new StandardPricing().calculate(mixedOrder), "23.00", "0.00", "23.00");
        }
    }

    @Nested
    class HappyHour {
        @Test
        @DisplayName("20 % off drinks only: 5.00 of drinks -> 1.00 discount")
        void discountsDrinksOnly() {
            assertResult(new HappyHourPricing().calculate(mixedOrder), "23.00", "1.00", "22.00");
        }

        @Test
        void noDrinksMeansNoDiscount() {
            assertResult(new HappyHourPricing().calculate(List.of(line(burger(), 1))), "9.00", "0.00", "9.00");
        }
    }

    @Nested
    class Loyalty {
        @Test
        void tenPercentOffEverything() {
            assertResult(new LoyaltyPricing().calculate(mixedOrder), "23.00", "2.30", "20.70");
        }

        @Test
        @DisplayName("discount is rounded HALF_UP to cents, e.g. 10 % of 6.75 = 0.675 -> 0.68")
        void roundsHalfUp() {
            List<OrderLine> lines = List.of(line(burger(), 1), line(cola(), 1)); // 9.00 + 2.50 = 11.50
            assertResult(new LoyaltyPricing().calculate(lines), "11.50", "1.15", "10.35");

            OrderLine tiramisuWithSauce = line(tiramisu(), 1, AddOn.EXTRA_SAUCE);   // 6.00 + 0.75 = 6.75
            assertResult(new LoyaltyPricing().calculate(List.of(tiramisuWithSauce)), "6.75", "0.68", "6.07");
        }
    }

    @Nested
    class Bulk {
        @Test
        @DisplayName("subtotal below 100.00: no discount")
        void belowThreshold() {
            assertResult(new BulkOrderPricing().calculate(List.of(line(pizza(), 9))), "99.00", "0.00", "99.00");
        }

        @Test
        @DisplayName("subtotal exactly 100.00: 15 % off (boundary is inclusive)")
        void atThreshold() {
            List<OrderLine> lines = List.of(line(cola(), 40));   // 40 x 2.50 = 100.00
            assertResult(new BulkOrderPricing().calculate(lines), "100.00", "15.00", "85.00");
        }

        @Test
        void aboveThreshold() {
            assertResult(new BulkOrderPricing().calculate(List.of(line(pizza(), 10))), "110.00", "16.50", "93.50");
        }
    }

    @Test
    @DisplayName("every strategy reports the type it implements")
    void typesMatch() {
        assertThat(new StandardPricing().type()).isEqualTo(PricingType.STANDARD);
        assertThat(new HappyHourPricing().type()).isEqualTo(PricingType.HAPPY_HOUR);
        assertThat(new LoyaltyPricing().type()).isEqualTo(PricingType.LOYALTY);
        assertThat(new BulkOrderPricing().type()).isEqualTo(PricingType.BULK);
    }

    @Test
    void resultAmountsHaveTwoDecimals() {
        PricingResult result = new LoyaltyPricing().calculate(mixedOrder);

        assertThat(result.subtotal().scale()).isEqualTo(2);
        assertThat(result.discount().scale()).isEqualTo(2);
        assertThat(result.total().scale()).isEqualTo(2);
    }
}
