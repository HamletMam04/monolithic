package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.order.OrderLine;
import com.restaurant.ordermanager.domain.order.addon.AddOn;

import java.math.BigDecimal;
import java.util.Set;

/** JSON representation of one order line. */
public record OrderLineResponse(
        Long menuItemId,
        String description,
        MenuCategory category,
        int quantity,
        Set<AddOn> addOns,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {

    public static OrderLineResponse from(OrderLine line) {
        return new OrderLineResponse(line.getMenuItemId(), line.getDescription(), line.getCategory(),
                line.getQuantity(), line.getAddOns(), line.getUnitPrice(), line.lineTotal());
    }
}
