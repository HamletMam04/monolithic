package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.exception.MenuItemNotFoundException;
import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.menu.MenuItemFactory;
import com.restaurant.ordermanager.domain.repository.MenuItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Menu use cases UC-1 (add item), UC-2 (change availability) and UC-3 (browse menu). */
@Service
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final MenuItemFactory menuItemFactory;

    public MenuService(MenuItemRepository menuItemRepository, MenuItemFactory menuItemFactory) {
        this.menuItemRepository = menuItemRepository;
        this.menuItemFactory = menuItemFactory;
    }

    @Transactional(readOnly = true)
    public List<MenuItem> listMenu(boolean availableOnly) {
        return availableOnly ? menuItemRepository.findAvailable() : menuItemRepository.findAll();
    }

    /** UC-1: the factory picks the right subclass for the category. */
    @Transactional
    public MenuItem addMenuItem(MenuCategory category, String name, BigDecimal basePrice) {
        MenuItem item = menuItemFactory.create(category, name, basePrice);
        return menuItemRepository.save(item);
    }

    /** UC-2 */
    @Transactional
    public MenuItem setAvailability(Long id, boolean available) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new MenuItemNotFoundException(id));
        item.setAvailable(available);
        return menuItemRepository.save(item);
    }
}
