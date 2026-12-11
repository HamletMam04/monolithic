package com.restaurant.ordermanager.domain.order;

import java.util.concurrent.atomic.AtomicLong;

/**
 * <b>Design pattern: Singleton.</b>
 *
 * <p>Order numbers (ORD-0001, ORD-0002, ...) must be unique across the whole application, so
 * there must be exactly one counter. The classic Singleton guarantees that:
 * <ul>
 *   <li>the constructor is {@code private}, so no other class can call {@code new};</li>
 *   <li>the single instance is created eagerly in a {@code static final} field, which the JVM
 *       initialises exactly once and thread-safely when the class is first loaded;</li>
 *   <li>{@link #getInstance()} is the only way to reach it.</li>
 * </ul>
 * The counter is an {@link AtomicLong}, so two requests arriving at the same time can never get
 * the same number (NFR-9).
 *
 * <p>It is deliberately not a Spring bean: {@link OrderBuilder} is created with {@code new} and
 * reaches the generator directly, so the pattern is explicit rather than a container setting.
 */
public final class OrderNumberGenerator {

    private static final OrderNumberGenerator INSTANCE = new OrderNumberGenerator();

    private final AtomicLong counter = new AtomicLong();

    private OrderNumberGenerator() {
    }

    public static OrderNumberGenerator getInstance() {
        return INSTANCE;
    }

    /** Returns the next order number, e.g. {@code ORD-0001}. */
    public String next() {
        return "ORD-%04d".formatted(counter.incrementAndGet());
    }

    /** Test support only (package-private): restarts numbering so tests are repeatable. */
    void reset() {
        counter.set(0);
    }
}
