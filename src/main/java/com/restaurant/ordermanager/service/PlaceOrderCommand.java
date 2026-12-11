package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.pricing.PricingType;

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

    public record Line(Long menuItemId, int quantity, Set<AddOn> addOns) {
    }
}
