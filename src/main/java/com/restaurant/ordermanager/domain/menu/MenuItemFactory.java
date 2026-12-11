package com.restaurant.ordermanager.domain.menu;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * <b>Design pattern: Factory (Factory Method).</b>
 *
 * <p>Callers ask for "a DRINK called Cola costing 2.50" and get back a {@link MenuItem} without
 * knowing that the concrete class is {@link Drink}. The factory is the only place that maps a
 * {@link MenuCategory} to a subclass (their constructors are package-private), and it validates
 * the input once, so every menu item in the system is valid.
 *
 * <p>Adding a new category means: one new subclass + one new {@code case} here. Callers
 * ({@code MenuService}, {@code SampleMenuLoader}) do not change.
 *
 * <p>It is a Spring {@code @Component} only so it can be injected (and mocked in tests); the
 * pattern itself is the {@link #create} method.
 */
@Component
public class MenuItemFactory {

    public MenuItem create(MenuCategory category, String name, BigDecimal basePrice) {
        if (category == null) {
            throw new IllegalArgumentException("Menu category is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Menu item name is required");
        }
        if (basePrice == null || basePrice.signum() <= 0) {
            throw new IllegalArgumentException("Menu item price must be greater than 0");
        }
        String cleanName = name.trim();
        BigDecimal price = basePrice.setScale(2, RoundingMode.HALF_UP);

        // A switch over an enum must cover every constant, so the compiler reminds us
        // to update this method when a new category is added.
        return switch (category) {
            case MAIN -> new MainDish(cleanName, price);
            case DRINK -> new Drink(cleanName, price);
            case DESSERT -> new Dessert(cleanName, price);
        };
    }
}
