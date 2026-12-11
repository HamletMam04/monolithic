package com.restaurant.ordermanager.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.restaurant.ordermanager.acceptance.RestaurantApi;
import com.restaurant.ordermanager.domain.notification.KitchenDisplayListener;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Steps for order_lifecycle.feature (UC-5 ... UC-8): the State and Observer patterns end to end. */
public class LifecycleSteps {

    /** The API calls needed to bring a new order into each status. */
    private static final Map<String, List<String>> PATH_TO_STATUS = Map.of(
            "PLACED", List.of(),
            "PREPARING", List.of("start-preparing"),
            "READY", List.of("start-preparing", "mark-ready"),
            "SERVED", List.of("start-preparing", "mark-ready", "serve"),
            "CANCELLED", List.of("cancel"));

    private final RestaurantApi api;
    private final KitchenDisplayListener kitchenDisplay;

    // cucumber-spring can also inject real application beans, here the kitchen-display observer
    public LifecycleSteps(RestaurantApi api, KitchenDisplayListener kitchenDisplay) {
        this.api = api;
        this.kitchenDisplay = kitchenDisplay;
    }

    @Given("an order in status {string}")
    public void anOrderInStatus(String status) {
        api.placeOrder(Map.of("tableNumber", 9,
                "lines", List.of(Map.of("menuItemId", api.menuItemId("Burger"), "quantity", 1))));
        for (String action : PATH_TO_STATUS.get(status)) {
            requestAction(action);
            assertThat(api.lastStatus()).isEqualTo(200);
        }
        assertThat(api.lastBody().get("status").asText()).isEqualTo(status);
    }

    @When("the kitchen starts preparing the order")
    public void theKitchenStartsPreparingTheOrder() {
        requestAction("start-preparing");
    }

    @When("the kitchen marks the order ready")
    public void theKitchenMarksTheOrderReady() {
        requestAction("mark-ready");
    }

    @When("the waiter serves the order")
    public void theWaiterServesTheOrder() {
        requestAction("serve");
    }

    @When("the waiter cancels the order")
    public void theWaiterCancelsTheOrder() {
        requestAction("cancel");
    }

    @When("the {string} action is requested")
    public void requestAction(String action) {
        api.post("/api/orders/" + api.currentOrderId() + "/" + action, null);
    }

    @Then("the stored order is still {string}")
    public void theStoredOrderIsStill(String status) {
        JsonNode order = api.get("/api/orders/" + api.currentOrderId());
        assertThat(order.get("status").asText()).isEqualTo(status);
    }

    @Then("the customer has received these notifications:")
    public void theCustomerHasReceived(List<String> expectedTemplates) {
        JsonNode response = api.get("/api/orders/" + api.currentOrderId() + "/notifications");
        String orderNumber = api.get("/api/orders/" + api.currentOrderId()).get("orderNumber").asText();

        List<String> messages = new ArrayList<>();
        response.get("messages").forEach(node -> messages.add(node.asText()));
        // Feature files write <number> because the real order number is only known at runtime.
        List<String> expected = expectedTemplates.stream().map(t -> t.replace("<number>", orderNumber)).toList();
        assertThat(messages).containsExactlyElementsOf(expected);
    }

    @Then("the kitchen display shows the order")
    public void theKitchenDisplayShowsTheOrder() {
        assertThat(kitchenDisplay.activeOrders()).contains(currentOrderNumber());
    }

    @Then("the kitchen display does not show the order")
    public void theKitchenDisplayDoesNotShowTheOrder() {
        assertThat(kitchenDisplay.activeOrders()).doesNotContain(currentOrderNumber());
    }

    @When("the manager lists orders with status {string}")
    public void theManagerListsOrdersWithStatus(String status) {
        api.get("/api/orders?status=" + status);
    }

    @Then("the list contains the order")
    public void theListContainsTheOrder() {
        List<Long> ids = new ArrayList<>();
        api.lastBody().forEach(order -> ids.add(order.get("id").asLong()));
        assertThat(ids).contains(api.currentOrderId());
    }

    @Then("every order in the list has status {string}")
    public void everyOrderInTheListHasStatus(String status) {
        api.lastBody().forEach(order -> assertThat(order.get("status").asText()).isEqualTo(status));
    }

    private String currentOrderNumber() {
        return api.get("/api/orders/" + api.currentOrderId()).get("orderNumber").asText();
    }
}
