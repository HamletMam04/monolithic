package com.restaurant.ordermanager.api.dto;

import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.pricing.PricingType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** JSON representation of an order with its lines and prices. */
public record OrderResponse(
        Long id,
        String orderNumber,
        int tableNumber,
        String customerName,
        OrderStatus status,
        PricingType pricingType,
        List<OrderLineResponse> lines,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getTableNumber(),
                order.getCustomerName(),
                order.getStatus(),
                order.getPricingType(),
                order.getLines().stream().map(OrderLineResponse::from).toList(),
                order.getSubtotal(),
                order.getDiscount(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
