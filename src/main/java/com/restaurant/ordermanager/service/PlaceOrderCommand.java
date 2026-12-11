package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.pricing.PricingType;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Input of the "place order" use case, in service-layer terms.
 *
 * <p>Why not pass the web DTO ({@code CreateOrderRequest}) straight in? The service layer would
 * then depend on the API layer above it, breaking the layering rule. The controller converts its
 * DTO into this command instead.
 */
public record PlaceOrderCommand(
        int tableNumber,
        String customerName,
        PricingType pricingType,
        List<Line> lines) {

    /**
     * One requested line.
     *
     * <p>The compact constructor (a record constructor without a parameter list) normalises
     * {@code addOns} into an {@link EnumSet}. An EnumSet always iterates in the order the constants
     * are declared in {@link AddOn} (cheese, sauce, large). A plain HashSet, which Jackson creates
     * from JSON, has no defined order, so the decorators, and therefore the line description,
     * would be applied in a random order.
     */
    public record Line(Long menuItemId, int quantity, Set<AddOn> addOns) {

        public Line {
            addOns = (addOns == null || addOns.isEmpty())
                    ? Collections.unmodifiableSet(EnumSet.noneOf(AddOn.class))
                    : Collections.unmodifiableSet(EnumSet.copyOf(addOns));
        }
    }
}
