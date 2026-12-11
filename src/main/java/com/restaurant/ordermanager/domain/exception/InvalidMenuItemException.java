package com.restaurant.ordermanager.domain.exception;

/** Thrown when a new menu item has invalid data: no name, no category, price not above 0 (HTTP 400). */
public class InvalidMenuItemException extends BusinessRuleException {

    public InvalidMenuItemException(String message) {
        super(message);
    }
}
