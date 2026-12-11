package com.restaurant.ordermanager.domain.pricing;

/** The pricing rules a waiter can choose for an order. Each has one {@link PricingStrategy}. */
public enum PricingType {
    STANDARD,
    HAPPY_HOUR,
    LOYALTY,
    BULK
}
