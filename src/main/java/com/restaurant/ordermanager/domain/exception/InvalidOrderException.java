package com.restaurant.ordermanager.domain.exception;

/**
 * Thrown when an order breaks a business rule: no lines, invalid table, unavailable item,
 * add-on not allowed for the item, ... (HTTP 400).
 */
public class InvalidOrderException extends BusinessRuleException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
