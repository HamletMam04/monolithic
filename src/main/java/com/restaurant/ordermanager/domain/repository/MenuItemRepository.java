package com.restaurant.ordermanager.domain.repository;

import com.restaurant.ordermanager.domain.menu.MenuItem;

import java.util.List;
import java.util.Optional;

/**
 * <b>Design pattern: Repository</b> for menu items. See {@link OrderRepository} for the rationale.
 * Implemented by {@code persistence.JpaMenuItemRepository}.
 */
public interface MenuItemRepository {

    MenuItem save(MenuItem menuItem);

    Optional<MenuItem> findById(Long id);

    List<MenuItem> findAll();

    List<MenuItem> findAvailable();
}
