package com.restaurant.ordermanager.api;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.MenuItemNotFoundException;
import com.restaurant.ordermanager.domain.menu.MenuCategory;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.menu.MenuItemFactory;
import com.restaurant.ordermanager.service.MenuService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer slice test for the menu endpoints (see {@link OrderControllerTest} for how it works). */
@WebMvcTest(MenuController.class)
class MenuControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MenuService menuService;

    @Test
    void listMenu() throws Exception {
        when(menuService.listMenu(true)).thenReturn(List.of(TestData.cola()));

        mvc.perform(get("/api/menu").param("availableOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Cola"))
                .andExpect(jsonPath("$[0].category").value("DRINK"))
                .andExpect(jsonPath("$[0].allowedAddOns[0]").value("LARGE_SIZE"));
    }

    @Test
    void createMenuItem() throws Exception {
        MenuItem mojito = TestData.withId(
                new MenuItemFactory().create(MenuCategory.DRINK, "Mojito", new BigDecimal("5.50")), 9L);
        when(menuService.addMenuItem(any(), any(), any())).thenReturn(mojito);

        mvc.perform(post("/api/menu").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Mojito\", \"category\": \"DRINK\", \"price\": 5.50}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/menu/9"))
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.price").value(5.50));
    }

    @Test
    void invalidMenuItemIs400() throws Exception {
        mvc.perform(post("/api/menu").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"category\": \"DRINK\", \"price\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "name: must not be blank; price: must be greater than or equal to 0.01"));

        verifyNoInteractions(menuService);
    }

    @Test
    void setAvailability() throws Exception {
        MenuItem cola = TestData.cola();
        cola.setAvailable(false);
        when(menuService.setAvailability(4L, false)).thenReturn(cola);

        mvc.perform(patch("/api/menu/4/availability").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void setAvailabilityOfUnknownItemIs404() throws Exception {
        when(menuService.setAvailability(99L, true)).thenThrow(new MenuItemNotFoundException(99L));

        mvc.perform(patch("/api/menu/99/availability").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\": true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Menu item 99 not found"));
    }
}
