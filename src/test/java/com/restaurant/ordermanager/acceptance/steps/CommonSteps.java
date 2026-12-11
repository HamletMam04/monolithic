package com.restaurant.ordermanager.acceptance.steps;

import com.restaurant.ordermanager.acceptance.RestaurantApi;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps shared by several features. Each method is bound to a Gherkin line by the text in its
 * annotation; {@code {int}} and {@code {string}} are placeholders whose values become the method
 * parameters.
 */
public class CommonSteps {

    private final RestaurantApi api;

    public CommonSteps(RestaurantApi api) {   // cucumber-spring injects the scenario's RestaurantApi
        this.api = api;
    }

    @Given("the restaurant has its sample menu")
    public void theRestaurantHasItsSampleMenu() {
        assertThat(api.get("/api/menu")).hasSizeGreaterThanOrEqualTo(8);
        assertThat(api.lastStatus()).isEqualTo(200);
    }

    @Then("the response status is {int}")
    public void theResponseStatusIs(int expected) {
        assertThat(api.lastStatus())
                .as("HTTP status, body was: %s", api.lastBody())
                .isEqualTo(expected);
    }

    @Then("the error message contains {string}")
    public void theErrorMessageContains(String text) {
        assertThat(api.lastBody().get("message").asText()).contains(text);
    }
}
