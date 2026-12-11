package com.restaurant.ordermanager.acceptance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.stream.StreamSupport;

/**
 * Test-only HTTP client and per-scenario memory (Cucumber calls this the "World").
 *
 * <p>{@code @ScenarioScope}: a fresh instance for every scenario, so the "last response" and
 * "current order" of one scenario never leak into the next. All step-definition classes share the
 * same instance within a scenario, which is how a {@code @When} step hands its response to a
 * {@code @Then} step in another class.
 */
@Component
@ScenarioScope
public class RestaurantApi {

    private final RestClient client;
    private final ObjectMapper objectMapper;

    private int lastStatus;
    private JsonNode lastBody;
    private Long currentOrderId;

    public RestaurantApi(@Value("${local.server.port}") int port, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .requestFactory(new JdkClientHttpRequestFactory())   // supports PATCH
                // Don't throw on 4xx/5xx: error responses are exactly what some scenarios check.
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build();
    }

    public JsonNode get(String path) {
        return send(HttpMethod.GET, path, null);
    }

    public JsonNode post(String path, Object body) {
        return send(HttpMethod.POST, path, body);
    }

    public JsonNode patch(String path, Object body) {
        return send(HttpMethod.PATCH, path, body);
    }

    private JsonNode send(HttpMethod method, String path, Object body) {
        RestClient.RequestBodySpec request = client.method(method).uri(path);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        ResponseEntity<String> response = request.retrieve().toEntity(String.class);
        lastStatus = response.getStatusCode().value();
        lastBody = parse(response.getBody());
        return lastBody;
    }

    private JsonNode parse(String json) {
        try {
            return (json == null || json.isBlank()) ? null : objectMapper.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Response is not JSON: " + json, e);
        }
    }

    /** Finds a menu item's id by its name, so feature files can say "Burger" instead of "1". */
    public long menuItemId(String name) {
        JsonNode menu = get("/api/menu");
        return StreamSupport.stream(menu.spliterator(), false)
                .filter(item -> item.get("name").asText().equals(name))
                .findFirst()
                .map(item -> item.get("id").asLong())
                .orElseThrow(() -> new IllegalArgumentException("No menu item named " + name));
    }

    public JsonNode placeOrder(Map<String, Object> body) {
        JsonNode response = post("/api/orders", body);
        if (lastStatus == 201) {
            currentOrderId = response.get("id").asLong();
        }
        return response;
    }

    public int lastStatus() {
        return lastStatus;
    }

    public JsonNode lastBody() {
        return lastBody;
    }

    public Long currentOrderId() {
        if (currentOrderId == null) {
            throw new IllegalStateException("No order has been placed in this scenario");
        }
        return currentOrderId;
    }
}
