package com.restaurant.ordermanager.persistence;

import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.repository.MenuItemRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** <b>Repository pattern — implementation</b> of {@link MenuItemRepository} using Spring Data JPA. */
@Repository
public class JpaMenuItemRepository implements MenuItemRepository {

    private final SpringDataMenuItemJpaRepository jpa;

    public JpaMenuItemRepository(SpringDataMenuItemJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public MenuItem save(MenuItem menuItem) {
        return jpa.save(menuItem);
    }

    @Override
    public Optional<MenuItem> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public List<MenuItem> findAll() {
        return jpa.findAllByOrderByIdAsc();
    }

    @Override
    public List<MenuItem> findAvailable() {
        return jpa.findByAvailableTrueOrderByIdAsc();
    }
}
