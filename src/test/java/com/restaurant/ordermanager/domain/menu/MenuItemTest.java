package com.restaurant.ordermanager.domain.menu;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Refactoring R5: the menu item owns its ordering rules and builds the decorator chain. */
class MenuItemTest {

    @Test
    @DisplayName("an available item with allowed add-ons becomes a decorated order item")
    void buildsDecoratedItem() {
        OrderItemComponent item = TestData.burger().toOrderItem(List.of(AddOn.EXTRA_CHEESE, AddOn.LARGE_SIZE));

        assertThat(item.description()).isEqualTo("Burger + extra cheese + large");
        assertThat(item.unitPrice()).isEqualByComparingTo("12.50");
    }

    @Test
    void noAddOnsGivesThePlainItem() {
        OrderItemComponent item = TestData.cola().toOrderItem(List.of());

        assertThat(item.description()).isEqualTo("Cola");
        assertThat(item.unitPrice()).isEqualByComparingTo("2.50");
    }

    @Test
    void unavailableItemCannotBeOrdered() {
        MenuItem cola = TestData.cola();
        cola.setAvailable(false);

        assertThatThrownBy(() -> cola.toOrderItem(List.of()))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Menu item 'Cola' is not available");
    }

    @Test
    void addOnNotAllowedForTheCategoryIsRejected() {
        assertThatThrownBy(() -> TestData.cola().toOrderItem(List.of(AddOn.EXTRA_CHEESE)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Add-on EXTRA_CHEESE is not allowed for 'Cola'");
    }
}
