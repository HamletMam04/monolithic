package com.restaurant.ordermanager.domain.menu;

/** The kinds of menu item. The category decides which {@link MenuItem} subclass the factory creates. */
public enum MenuCategory {
    MAIN,
    DRINK,
    DESSERT
}
