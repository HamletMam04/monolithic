package com.restaurant.ordermanager.api.dto;

import java.util.List;

/** JSON body of {@code GET /api/orders/{id}/notifications}. */
public record NotificationResponse(Long orderId, List<String> messages) {
}
