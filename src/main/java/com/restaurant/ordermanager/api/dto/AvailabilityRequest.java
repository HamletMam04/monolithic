package com.restaurant.ordermanager.api.dto;

import jakarta.validation.constraints.NotNull;

/** JSON body of {@code PATCH /api/menu/{id}/availability}. */
public record AvailabilityRequest(@NotNull Boolean available) {
}
