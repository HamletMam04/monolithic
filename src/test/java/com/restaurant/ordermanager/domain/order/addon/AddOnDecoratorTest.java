package com.restaurant.ordermanager.domain.order.addon;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Decorator pattern: each add-on wraps the previous object and adds its price and label. */
class AddOnDecoratorTest {

    private final MenuItem burger = TestData.burger();   // 9.00

    @Test
    @DisplayName("a plain item has the menu price and name and no add-ons")
    void baseItem() {
        OrderItemComponent item = new BaseOrderItem(burger);

        assertThat(item.unitPrice()).isEqualByComparingTo("9.00");
        assertThat(item.description()).isEqualTo("Burger");
        assertThat(item.addOns()).isEmpty();
        assertThat(item.menuItem()).isSameAs(burger);
    }

    @Test
    @DisplayName("one decorator adds its price and label")
    void singleDecorator() {
        OrderItemComponent item = new ExtraCheeseDecorator(new BaseOrderItem(burger));

        assertThat(item.unitPrice()).isEqualByComparingTo("10.50");
        assertThat(item.description()).isEqualTo("Burger + extra cheese");
        assertThat(item.addOns()).containsExactly(AddOn.EXTRA_CHEESE);
    }

    @Test
    @DisplayName("decorators stack: 9.00 + 1.50 cheese + 0.75 sauce + 2.00 large = 13.25")
    void stackedDecorators() {
        OrderItemComponent item =
                new LargeSizeDecorator(new ExtraSauceDecorator(new ExtraCheeseDecorator(new BaseOrderItem(burger))));

        assertThat(item.unitPrice()).isEqualByComparingTo("13.25");
        assertThat(item.description()).isEqualTo("Burger + extra cheese + extra sauce + large");
        assertThat(item.addOns()).containsExactly(AddOn.EXTRA_CHEESE, AddOn.EXTRA_SAUCE, AddOn.LARGE_SIZE);
        assertThat(item.menuItem()).isSameAs(burger);   // the core item is reachable through every layer
    }

    @Test
    @DisplayName("AddOn.decorate() wraps the item in the matching decorator class")
    void enumCreatesMatchingDecorator() {
        OrderItemComponent base = new BaseOrderItem(burger);

        assertThat(AddOn.EXTRA_CHEESE.decorate(base)).isInstanceOf(ExtraCheeseDecorator.class);
        assertThat(AddOn.EXTRA_SAUCE.decorate(base)).isInstanceOf(ExtraSauceDecorator.class);
        assertThat(AddOn.LARGE_SIZE.decorate(base)).isInstanceOf(LargeSizeDecorator.class);
    }

    @Test
    @DisplayName("decorating does not change the wrapped object")
    void wrappedObjectUnchanged() {
        OrderItemComponent base = new BaseOrderItem(burger);
        AddOn.LARGE_SIZE.decorate(base);

        assertThat(base.unitPrice()).isEqualByComparingTo("9.00");
        assertThat(base.addOns()).isEmpty();
    }
}
