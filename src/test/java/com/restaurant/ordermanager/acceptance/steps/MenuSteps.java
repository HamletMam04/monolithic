package com.restaurant.ordermanager.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.restaurant.ordermanager.acceptance.RestaurantApi;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Steps for menu.feature (UC-1, UC-2, UC-3). */
public class MenuSteps {

    private final RestaurantApi api;

    public MenuSteps(RestaurantApi api) {
        this.api = api;
    }

    @When("the waiter browses the available menu")
    public void theWaiterBrowsesTheAvailableMenu() {
        api.get("/api/menu?availableOnly=true");
    }

    @Then("the menu contains {string} in category {string}")
    public void theMenuContains(String name, String category) {
        JsonNode match = findByName(api.lastBody(), name);
        assertThat(match).as("menu item %s", name).isNotNull();
        assertThat(match.get("category").asText()).isEqualTo(category);
    }

    @Then("the menu does not contain {string}")
    public void theMenuDoesNotContain(String name) {
        assertThat(findByName(api.lastBody(), name)).isNull();
    }

    @When("the manager adds a {string} item {string} priced {bigdecimal}")
    public void theManagerAddsAnItem(String category, String name, BigDecimal price) {
        api.post("/api/menu", Map.of("category", category, "name", name, "price", price));
    }

    @When("the manager marks {string} as unavailable")
    public void theManagerMarksAsUnavailable(String name) {
        api.patch("/api/menu/" + api.menuItemId(name) + "/availability", Map.of("available", false));
    }

    @Then("the new item allows the add-ons {string}")
    public void theNewItemAllowsTheAddOns(String addOns) {
        List<String> actual = new ArrayList<>();
        api.lastBody().get("allowedAddOns").forEach(node -> actual.add(node.asText()));
        assertThat(actual).containsExactlyInAnyOrderElementsOf(Arrays.asList(addOns.split(",\\s*")));
    }

    @Then("the item is available")
    public void theItemIsAvailable() {
        assertThat(api.lastBody().get("available").asBoolean()).isTrue();
    }

    private static JsonNode findByName(JsonNode items, String name) {
        for (JsonNode item : items) {
            if (item.get("name").asText().equals(name)) {
                return item;
            }
        }
        return null;
    }
}
