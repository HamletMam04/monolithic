package com.restaurant.ordermanager.api;

import com.restaurant.ordermanager.api.dto.AvailabilityRequest;
import com.restaurant.ordermanager.api.dto.CreateMenuItemRequest;
import com.restaurant.ordermanager.api.dto.MenuItemResponse;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** REST endpoints for the menu (UC-1, UC-2, UC-3). Converts JSON <-> DTOs and calls {@link MenuService}. */
@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public List<MenuItemResponse> list(@RequestParam(defaultValue = "false") boolean availableOnly) {
        return menuService.listMenu(availableOnly).stream().map(MenuItemResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<MenuItemResponse> create(@Valid @RequestBody CreateMenuItemRequest request) {
        MenuItem item = menuService.addMenuItem(request.category(), request.name(), request.price());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(item.getId()).toUri();
        return ResponseEntity.created(location).body(MenuItemResponse.from(item));   // 201 + Location header
    }

    @PatchMapping("/{id}/availability")
    public MenuItemResponse setAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return MenuItemResponse.from(menuService.setAvailability(id, request.available()));
    }
}
