package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** One line inside {@link CreateOrderRequest}. {@code addOns} may be omitted. */
public record OrderLineRequest(
        @NotNull Long menuItemId,
        @NotNull @Min(1) Integer quantity,
        Set<AddOn> addOns) {
}
