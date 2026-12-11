package com.restaurant.ordermanager.domain.exception;

/** Thrown when no order exists with the requested id (HTTP 404). */
public class OrderNotFoundException extends ResourceNotFoundException {

    public OrderNotFoundException(Long orderId) {
        super("Order " + orderId + " not found");
    }
}
