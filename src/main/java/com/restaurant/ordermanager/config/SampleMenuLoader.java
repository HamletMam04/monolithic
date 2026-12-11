package com.restaurant.ordermanager.config;

import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.service.MenuService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Loads a sample menu at start-up (FR-5) so the application can be demonstrated immediately.
 * It goes through {@link MenuService}, so the items are created by the Factory like any other.
 * A {@link CommandLineRunner} runs once, after the application context has started.
 */
@Component
public class SampleMenuLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleMenuLoader.class);

    private final MenuService menuService;

    public SampleMenuLoader(MenuService menuService) {
        this.menuService = menuService;
    }

    @Override
    public void run(String... args) {
        if (!menuService.listMenu(false).isEmpty()) {
            return;
        }
        add(MenuCategory.MAIN, "Burger", "9.00");
        add(MenuCategory.MAIN, "Margherita Pizza", "11.00");
        add(MenuCategory.MAIN, "Caesar Salad", "7.50");
        add(MenuCategory.DRINK, "Cola", "2.50");
        add(MenuCategory.DRINK, "Lemonade", "3.00");
        add(MenuCategory.DRINK, "Espresso", "2.00");
        add(MenuCategory.DESSERT, "Tiramisu", "6.00");
        add(MenuCategory.DESSERT, "Ice Cream", "4.50");
        log.info("Sample menu loaded with {} items", menuService.listMenu(false).size());
    }

    private void add(MenuCategory category, String name, String price) {
        menuService.addMenuItem(category, name, new BigDecimal(price));
    }
}
