package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** JSON body of {@code POST /api/menu}. The annotations are checked by {@code @Valid}. */
public record CreateMenuItemRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull MenuCategory category,
        @NotNull @DecimalMin(value = "0.01") BigDecimal price) {
}
