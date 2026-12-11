package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.pricing.PricingType;
import com.restaurant.ordermanager.service.PlaceOrderCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

/**
 * JSON body of {@code POST /api/orders}. Validation here checks the <i>shape</i> of the request;
 * business rules (item exists, add-on allowed) are checked in the service and domain.
 * {@code @Valid} on {@code lines} makes the validator check every line too.
 */
public record CreateOrderRequest(
        @NotNull @Min(1) @Max(50) Integer tableNumber,
        @Size(max = 100) String customerName,
        PricingType pricingType,
        @NotEmpty List<@Valid @NotNull OrderLineRequest> lines) {

    /** Converts the web DTO into the service-layer command. */
    public PlaceOrderCommand toCommand() {
        List<PlaceOrderCommand.Line> commandLines = lines.stream()
                .map(l -> new PlaceOrderCommand.Line(l.menuItemId(), l.quantity(),
                        l.addOns() == null ? Set.of() : l.addOns()))
                .toList();
        return new PlaceOrderCommand(tableNumber, customerName, pricingType, commandLines);
    }
}
