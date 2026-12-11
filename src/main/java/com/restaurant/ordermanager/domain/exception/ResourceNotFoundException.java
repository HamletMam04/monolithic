package com.restaurant.ordermanager.domain.exception;

/**
 * Base class for "the thing you asked for does not exist". The web layer maps every subclass to
 * HTTP 404 with a single handler, so a new kind of resource needs no extra handler.
 */
public abstract class ResourceNotFoundException extends RuntimeException {

    protected ResourceNotFoundException(String message) {
        super(message);
    }
}
