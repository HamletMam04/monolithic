package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.domain.menu.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data interface for menu items; used only by {@link JpaMenuItemRepository}. */
interface SpringDataMenuItemJpaRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByAvailableTrueOrderByIdAsc();

    List<MenuItem> findAllByOrderByIdAsc();
}
