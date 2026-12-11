package com.restaurant.ordermanager.domain.menu;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** A drink; only a large size makes sense. Concrete product of {@link MenuItemFactory}. */
@Entity
@DiscriminatorValue("DRINK")
public class Drink extends MenuItem {

    private static final Set<AddOn> ALLOWED_ADD_ONS =
            Collections.unmodifiableSet(EnumSet.of(AddOn.LARGE_SIZE));

    protected Drink() {
        // for JPA
    }

    /** Package-private: application code must go through {@link MenuItemFactory}. */
    Drink(String name, BigDecimal basePrice) {
        super(name, basePrice);
    }

    @Override
    public MenuCategory getCategory() {
        return MenuCategory.DRINK;
    }

    @Override
    public Set<AddOn> allowedAddOns() {
        return ALLOWED_ADD_ONS;
    }
}
