package com.restaurant.ordermanager.domain.menu;

import com.restaurant.ordermanager.domain.exception.InvalidMenuItemException;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Factory pattern: the category decides the concrete class and its allowed add-ons. */
class MenuItemFactoryTest {

    private final MenuItemFactory factory = new MenuItemFactory();

    @Test
    @DisplayName("MAIN creates a MainDish that allows cheese, sauce and large")
    void createsMainDish() {
        MenuItem item = factory.create(MenuCategory.MAIN, "Burger", new BigDecimal("9.00"));

        assertThat(item).isInstanceOf(MainDish.class);
        assertThat(item.getCategory()).isEqualTo(MenuCategory.MAIN);
        assertThat(item.allowedAddOns())
                .containsExactlyInAnyOrder(AddOn.EXTRA_CHEESE, AddOn.EXTRA_SAUCE, AddOn.LARGE_SIZE);
    }

    @Test
    @DisplayName("DRINK creates a Drink that only allows a large size")
    void createsDrink() {
        MenuItem item = factory.create(MenuCategory.DRINK, "Cola", new BigDecimal("2.50"));

        assertThat(item).isInstanceOf(Drink.class);
        assertThat(item.allowedAddOns()).containsExactly(AddOn.LARGE_SIZE);
        assertThat(item.allows(AddOn.EXTRA_CHEESE)).isFalse();
    }

    @Test
    @DisplayName("DESSERT creates a Dessert that allows sauce and large")
    void createsDessert() {
        MenuItem item = factory.create(MenuCategory.DESSERT, "Tiramisu", new BigDecimal("6.00"));

        assertThat(item).isInstanceOf(Dessert.class);
        assertThat(item.allowedAddOns()).containsExactlyInAnyOrder(AddOn.EXTRA_SAUCE, AddOn.LARGE_SIZE);
    }

    @Test
    @DisplayName("new items are available, names are trimmed and prices rounded to cents")
    void normalisesInput() {
        MenuItem item = factory.create(MenuCategory.MAIN, "  Soup  ", new BigDecimal("4.999"));

        assertThat(item.getName()).isEqualTo("Soup");
        assertThat(item.getBasePrice()).isEqualByComparingTo("5.00");
        assertThat(item.getBasePrice().scale()).isEqualTo(2);
        assertThat(item.isAvailable()).isTrue();
    }

    @ParameterizedTest(name = "price {0} is rejected")
    @ValueSource(strings = {"0", "-1.00"})
    void rejectsNonPositivePrice(String price) {
        assertThatThrownBy(() -> factory.create(MenuCategory.MAIN, "Soup", new BigDecimal(price)))
                .isInstanceOf(InvalidMenuItemException.class)
                .hasMessageContaining("price");
    }

    @Test
    void rejectsBlankName() {
        assertThatThrownBy(() -> factory.create(MenuCategory.MAIN, " ", BigDecimal.ONE))
                .isInstanceOf(InvalidMenuItemException.class)
                .hasMessageContaining("name");
    }

    @Test
    void rejectsMissingCategory() {
        assertThatThrownBy(() -> factory.create(null, "Soup", BigDecimal.ONE))
                .isInstanceOf(InvalidMenuItemException.class)
                .hasMessageContaining("category");
    }
}
