package com.restaurant.ordermanager.domain.exception;

/**
 * Base class for "the client asked for something the business rules don't allow". The web
 * layer maps every subclass to HTTP 400 with one handler.
 *
 * <p>Added in the refactoring (R4). v1 mapped every {@link IllegalArgumentException} to 400, which
 * would also have reported genuine programming bugs as the client's fault.
 */
public abstract class BusinessRuleException extends RuntimeException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}
