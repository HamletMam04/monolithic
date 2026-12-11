package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.order.addon.AddOn;

import java.math.BigDecimal;
import java.util.Set;
import java.util.TreeSet;

/**
 * JSON representation of a menu item. Entities are never returned directly: the API contract
 * stays stable even if the entity changes, and no JPA internals leak into the JSON.
 */
public record MenuItemResponse(
        Long id,
        String name,
        MenuCategory category,
        BigDecimal price,
        boolean available,
        Set<AddOn> allowedAddOns) {

    public static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(item.getId(), item.getName(), item.getCategory(),
                item.getBasePrice(), item.isAvailable(), new TreeSet<>(item.allowedAddOns()));
    }
}
