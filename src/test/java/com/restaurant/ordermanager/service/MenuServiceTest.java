package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidMenuItemException;
import com.restaurant.ordermanager.domain.exception.MenuItemNotFoundException;
import com.restaurant.ordermanager.domain.menu.Drink;
import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.menu.MenuItemFactory;
import com.restaurant.ordermanager.domain.repository.MenuItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code @InjectMocks} creates the {@link MenuService} and passes in the {@code @Mock} repository
 * and the {@code @Spy} factory. A spy is a real object whose calls can also be verified.
 */
@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuItemRepository menuItemRepository;
    @Spy
    private MenuItemFactory menuItemFactory = new MenuItemFactory();
    @InjectMocks
    private MenuService menuService;

    @Test
    void addMenuItemUsesTheFactoryAndSaves() {
        when(menuItemRepository.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));

        MenuItem item = menuService.addMenuItem(MenuCategory.DRINK, "Mojito", new BigDecimal("5.50"));

        assertThat(item).isInstanceOf(Drink.class);
        verify(menuItemFactory).create(MenuCategory.DRINK, "Mojito", new BigDecimal("5.50"));
        verify(menuItemRepository).save(item);
    }

    @Test
    void invalidItemIsNotSaved() {
        assertThatThrownBy(() -> menuService.addMenuItem(MenuCategory.DRINK, "", BigDecimal.ONE))
                .isInstanceOf(InvalidMenuItemException.class);

        verify(menuItemRepository, never()).save(any());
    }

    @Test
    void listMenuAvailableOnly() {
        List<MenuItem> available = List.of(TestData.burger());
        when(menuItemRepository.findAvailable()).thenReturn(available);

        assertThat(menuService.listMenu(true)).isEqualTo(available);
        verify(menuItemRepository, never()).findAll();
    }

    @Test
    void listMenuAll() {
        when(menuItemRepository.findAll()).thenReturn(List.of());

        assertThat(menuService.listMenu(false)).isEmpty();
        verify(menuItemRepository, never()).findAvailable();
    }

    @Test
    void setAvailability() {
        MenuItem cola = TestData.cola();
        when(menuItemRepository.findById(4L)).thenReturn(Optional.of(cola));
        when(menuItemRepository.save(cola)).thenReturn(cola);

        MenuItem result = menuService.setAvailability(4L, false);

        assertThat(result.isAvailable()).isFalse();
    }

    @Test
    void setAvailabilityOfUnknownItem() {
        when(menuItemRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> menuService.setAvailability(99L, true))
                .isInstanceOf(MenuItemNotFoundException.class);
    }
}
