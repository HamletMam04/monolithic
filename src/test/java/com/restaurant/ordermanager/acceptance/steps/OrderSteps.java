package com.restaurant.ordermanager.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.restaurant.ordermanager.acceptance.RestaurantApi;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Steps for placing orders and checking prices (place_order.feature, pricing.feature). */
public class OrderSteps {

    private final RestaurantApi api;

    public OrderSteps(RestaurantApi api) {
        this.api = api;
    }

    /**
     * Gherkin data table, one row per order line:
     * <pre>
     *   | item   | quantity | addOns                   |
     *   | Burger | 2        | EXTRA_CHEESE, LARGE_SIZE |
     * </pre>
     * An empty cell arrives as {@code null}.
     */
    @When("the waiter places an order for table {int} with pricing {string}:")
    public void placeOrder(int table, String pricing, DataTable lines) {
        List<Map<String, Object>> requestLines = new ArrayList<>();
        for (Map<String, String> row : lines.asMaps()) {
            Map<String, Object> line = new HashMap<>();
            line.put("menuItemId", api.menuItemId(row.get("item")));
            line.put("quantity", Integer.parseInt(row.get("quantity")));
            String addOns = row.get("addOns");
            line.put("addOns", addOns == null ? List.of() : Arrays.asList(addOns.split(",\\s*")));
            requestLines.add(line);
        }
        Map<String, Object> body = new HashMap<>();
        body.put("tableNumber", table);
        body.put("pricingType", pricing);
        body.put("lines", requestLines);
        api.placeOrder(body);
    }

    @When("the waiter places an order for table {int} with {int} x {string}")
    public void placeSimpleOrder(int table, int quantity, String item) {
        api.placeOrder(simpleOrder(table, quantity, api.menuItemId(item), null));
    }

    @When("the waiter places an order for {int} x {string} with pricing {string}")
    public void placeSimpleOrderWithPricing(int quantity, String item, String pricing) {
        api.placeOrder(simpleOrder(1, quantity, api.menuItemId(item), pricing));
    }

    @When("the waiter places an order for table {int} with menu item id {long}")
    public void placeOrderWithUnknownItem(int table, long menuItemId) {
        api.placeOrder(simpleOrder(table, 1, menuItemId, null));
    }

    @When("the waiter places an order for table {int} with no lines")
    public void placeOrderWithoutLines(int table) {
        api.placeOrder(Map.of("tableNumber", table, "lines", List.of()));
    }

    @Given("an order has been placed for table {int} with {int} x {string}")
    public void anOrderHasBeenPlaced(int table, int quantity, String item) {
        placeSimpleOrder(table, quantity, item);
        assertThat(api.lastStatus()).isEqualTo(201);
    }

    @Then("the order status is {string}")
    public void theOrderStatusIs(String status) {
        assertThat(api.lastBody().get("status").asText()).isEqualTo(status);
    }

    @Then("the order has an order number")
    public void theOrderHasAnOrderNumber() {
        assertThat(api.lastBody().get("orderNumber").asText()).matches("ORD-\\d{4,}");
    }

    @Then("order line {int} is {string} at {bigdecimal} each")
    public void orderLineIs(int lineNumber, String description, BigDecimal unitPrice) {
        JsonNode line = api.lastBody().get("lines").get(lineNumber - 1);
        assertThat(line.get("description").asText()).isEqualTo(description);
        assertThat(line.get("unitPrice").decimalValue()).isEqualByComparingTo(unitPrice);
    }

    @Then("the order totals are subtotal {bigdecimal}, discount {bigdecimal}, total {bigdecimal}")
    public void theOrderTotalsAre(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {
        JsonNode order = api.lastBody();
        assertThat(order.get("subtotal").decimalValue()).as("subtotal").isEqualByComparingTo(subtotal);
        assertThat(order.get("discount").decimalValue()).as("discount").isEqualByComparingTo(discount);
        assertThat(order.get("total").decimalValue()).as("total").isEqualByComparingTo(total);
    }

    private static Map<String, Object> simpleOrder(int table, int quantity, long menuItemId, String pricing) {
        Map<String, Object> body = new HashMap<>();
        body.put("tableNumber", table);
        body.put("lines", List.of(Map.of("menuItemId", menuItemId, "quantity", quantity)));
        if (pricing != null) {
            body.put("pricingType", pricing);
        }
        return body;
    }
}
