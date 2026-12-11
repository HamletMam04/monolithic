package com.restaurant.ordermanager.domain.order;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.order.addon.BaseOrderItem;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import com.restaurant.ordermanager.domain.pricing.LoyaltyPricing;
import com.restaurant.ordermanager.domain.pricing.PricingType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Builder pattern: build() validates every rule and fills in the derived fields. */
class OrderBuilderTest {

    private final OrderItemComponent burger = new BaseOrderItem(TestData.burger());          // 9.00
    private final OrderItemComponent burgerWithCheese =
            AddOn.EXTRA_CHEESE.decorate(new BaseOrderItem(TestData.burger()));               // 10.50

    @Test
    @DisplayName("builds a PLACED order with number, lines and totals")
    void buildsValidOrder() {
        Order order = new OrderBuilder()
                .table(5)
                .customer("  Ana ")
                .line(burgerWithCheese, 2)
                .line(burger, 1)
                .build();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getOrderNumber()).matches("ORD-\\d{4,}");
        assertThat(order.getTableNumber()).isEqualTo(5);
        assertThat(order.getCustomerName()).isEqualTo("Ana");
        assertThat(order.getLines()).hasSize(2);
        assertThat(order.getLines().get(0).getDescription()).isEqualTo("Burger + extra cheese");
        assertThat(order.getSubtotal()).isEqualByComparingTo("30.00");   // 2 x 10.50 + 9.00
        assertThat(order.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("without a pricing strategy, STANDARD pricing (no discount) is used")
    void defaultsToStandardPricing() {
        Order order = new OrderBuilder().table(1).line(burger, 1).build();

        assertThat(order.getPricingType()).isEqualTo(PricingType.STANDARD);
        assertThat(order.getDiscount()).isEqualByComparingTo("0.00");
        assertThat(order.getTotal()).isEqualByComparingTo("9.00");
    }

    @Test
    @DisplayName("the chosen strategy calculates the totals")
    void usesGivenStrategy() {
        Order order = new OrderBuilder().table(1).line(burger, 2).pricing(new LoyaltyPricing()).build();

        assertThat(order.getPricingType()).isEqualTo(PricingType.LOYALTY);
        assertThat(order.getSubtotal()).isEqualByComparingTo("18.00");
        assertThat(order.getDiscount()).isEqualByComparingTo("1.80");
        assertThat(order.getTotal()).isEqualByComparingTo("16.20");
    }

    @Test
    void blankCustomerNameBecomesNull() {
        Order order = new OrderBuilder().table(1).customer("   ").line(burger, 1).build();

        assertThat(order.getCustomerName()).isNull();
    }

    @Test
    void eachOrderGetsADifferentNumber() {
        Order first = new OrderBuilder().table(1).line(burger, 1).build();
        Order second = new OrderBuilder().table(1).line(burger, 1).build();

        assertThat(first.getOrderNumber()).isNotEqualTo(second.getOrderNumber());
    }

    @Test
    void rejectsMissingTable() {
        assertThatThrownBy(() -> new OrderBuilder().line(burger, 1).build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Table number is required");
    }

    @ParameterizedTest(name = "table {0} is rejected")
    @ValueSource(ints = {0, 51, -3})
    void rejectsTableOutOfRange(int table) {
        assertThatThrownBy(() -> new OrderBuilder().table(table).line(burger, 1).build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("between 1 and 50");
    }

    @ParameterizedTest(name = "table {0} is accepted")
    @ValueSource(ints = {1, 50})
    void acceptsTableBoundaries(int table) {
        assertThat(new OrderBuilder().table(table).line(burger, 1).build().getTableNumber()).isEqualTo(table);
    }

    @Test
    void rejectsOrderWithoutLines() {
        assertThatThrownBy(() -> new OrderBuilder().table(1).build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("at least one line");
    }

    @Test
    void rejectsQuantityBelowOne() {
        assertThatThrownBy(() -> new OrderBuilder().table(1).line(burger, 0))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Quantity");
    }
}
