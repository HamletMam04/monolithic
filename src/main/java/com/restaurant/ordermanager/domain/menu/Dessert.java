package com.restaurant.ordermanager.domain.menu;

import com.restaurant.ordermanager.domain.order.addon.AddOn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** A dessert; allows extra sauce (topping) and a large portion. Concrete product of {@link MenuItemFactory}. */
@Entity
@DiscriminatorValue("DESSERT")
public class Dessert extends MenuItem {

    private static final Set<AddOn> ALLOWED_ADD_ONS =
            Collections.unmodifiableSet(EnumSet.of(AddOn.EXTRA_SAUCE, AddOn.LARGE_SIZE));

    protected Dessert() {
        // for JPA
    }

    /** Package-private: application code must go through {@link MenuItemFactory}. */
    Dessert(String name, BigDecimal basePrice) {
        super(name, basePrice);
    }

    @Override
    public MenuCategory getCategory() {
        return MenuCategory.DESSERT;
    }

    @Override
    public Set<AddOn> allowedAddOns() {
        return ALLOWED_ADD_ONS;
    }
}
