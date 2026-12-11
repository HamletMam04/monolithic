package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression test for a bug found by the Cucumber suite in Step 3: add-ons arrived in a HashSet,
 * so the decorators (and the line description) were applied in a random order between runs.
 */
class PlaceOrderCommandTest {

    @Test
    @DisplayName("add-ons are always in declaration order, whatever order they arrive in")
    void addOnsAreNormalisedToDeclarationOrder() {
        LinkedHashSet<AddOn> reversed = new LinkedHashSet<>(List.of(AddOn.LARGE_SIZE, AddOn.EXTRA_SAUCE, AddOn.EXTRA_CHEESE));

        PlaceOrderCommand.Line line = new PlaceOrderCommand.Line(1L, 1, reversed);

        assertThat(line.addOns()).containsExactly(AddOn.EXTRA_CHEESE, AddOn.EXTRA_SAUCE, AddOn.LARGE_SIZE);
    }

    @Test
    void missingAddOnsBecomeAnEmptySet() {
        assertThat(new PlaceOrderCommand.Line(1L, 1, null).addOns()).isEmpty();
    }

    @Test
    void addOnsCannotBeModifiedAfterwards() {
        PlaceOrderCommand.Line line = new PlaceOrderCommand.Line(1L, 1, null);

        assertThatThrownBy(() -> line.addOns().add(AddOn.LARGE_SIZE))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
