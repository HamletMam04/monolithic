package com.restaurant.ordermanager.domain.exception;

/** Thrown when no menu item exists with the requested id (HTTP 404). */
public class MenuItemNotFoundException extends ResourceNotFoundException {

    public MenuItemNotFoundException(Long menuItemId) {
        super("Menu item " + menuItemId + " not found");
    }
}
