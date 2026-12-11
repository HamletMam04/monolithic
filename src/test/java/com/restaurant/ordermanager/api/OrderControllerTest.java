package com.restaurant.ordermanager.api;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.exception.InvalidStateTransitionException;
import com.restaurant.ordermanager.domain.exception.OrderNotFoundException;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.pricing.PricingType;
import com.restaurant.ordermanager.service.OrderService;
import com.restaurant.ordermanager.service.PlaceOrderCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer slice test. {@code @WebMvcTest} starts only Spring MVC: this controller, JSON
 * conversion, validation and the {@code GlobalExceptionHandler}. There is no service, database
 * or server. {@code @MockitoBean} puts a Mockito mock of {@link OrderService} into that small
 * context, and {@link MockMvc} sends fake HTTP requests.
 *
 * <p>What this tests: URL mapping, JSON in/out, input validation, and exception -> status code.
 */
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    @DisplayName("POST /api/orders -> 201, Location header, JSON body; DTO converted to command")
    void placeOrder() throws Exception {
        when(orderService.placeOrder(any())).thenReturn(TestData.placedOrder(1L));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tableNumber": 5, "customerName": "Ana", "pricingType": "LOYALTY",
                         "lines": [{"menuItemId": 1, "quantity": 2, "addOns": ["EXTRA_CHEESE"]},
                                   {"menuItemId": 4, "quantity": 1}]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/orders/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.lines[0].description").value("Burger"))
                .andExpect(jsonPath("$.total").value(9.00));

        ArgumentCaptor<PlaceOrderCommand> command = ArgumentCaptor.forClass(PlaceOrderCommand.class);
        verify(orderService).placeOrder(command.capture());
        assertThat(command.getValue().tableNumber()).isEqualTo(5);
        assertThat(command.getValue().pricingType()).isEqualTo(PricingType.LOYALTY);
        assertThat(command.getValue().lines()).containsExactly(
                new PlaceOrderCommand.Line(1L, 2, Set.of(AddOn.EXTRA_CHEESE)),
                new PlaceOrderCommand.Line(4L, 1, Set.of()));   // omitted addOns become an empty set
    }

    @Test
    @DisplayName("invalid body -> 400 listing every invalid field, service never called")
    void validationErrors() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\": 99, \"lines\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "lines: must not be empty; tableNumber: must be less than or equal to 50"))
                .andExpect(jsonPath("$.path").value("/api/orders"));

        verifyNoInteractions(orderService);
    }

    @Test
    void lineWithZeroQuantityIsInvalid() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\": 1, \"lines\": [{\"menuItemId\": 1, \"quantity\": 0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("lines[0].quantity: must be greater than or equal to 1"));
    }

    @Test
    void unknownEnumValueIs400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\": 1, \"pricingType\": \"FREE\", \"lines\": [{\"menuItemId\": 1, \"quantity\": 1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body or invalid value"));
    }

    @Test
    void businessRuleViolationIs400() throws Exception {
        when(orderService.placeOrder(any())).thenThrow(new InvalidOrderException("Menu item 'Cola' is not available"));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\": 1, \"lines\": [{\"menuItemId\": 4, \"quantity\": 1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Menu item 'Cola' is not available"));
    }

    @Test
    void unknownOrderIs404() throws Exception {
        when(orderService.getOrder(42L)).thenThrow(new OrderNotFoundException(42L));

        mvc.perform(get("/api/orders/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Order 42 not found"));
    }

    @Test
    void illegalTransitionIs409() throws Exception {
        when(orderService.serve(1L))
                .thenThrow(new InvalidStateTransitionException(OrderStatus.PLACED, "serve"));

        mvc.perform(post("/api/orders/1/serve"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot serve an order in status PLACED"));
    }

    @Test
    @DisplayName("each lifecycle endpoint calls the matching facade method")
    void lifecycleEndpoints() throws Exception {
        Order order = TestData.placedOrder(1L);
        when(orderService.startPreparing(1L)).thenReturn(order);
        when(orderService.markReady(1L)).thenReturn(order);
        when(orderService.serve(1L)).thenReturn(order);
        when(orderService.cancel(1L)).thenReturn(order);

        for (String action : List.of("start-preparing", "mark-ready", "serve", "cancel")) {
            mvc.perform(post("/api/orders/1/" + action)).andExpect(status().isOk());
        }

        verify(orderService).startPreparing(1L);
        verify(orderService).markReady(1L);
        verify(orderService).serve(1L);
        verify(orderService).cancel(1L);
    }

    @Test
    void listByStatus() throws Exception {
        when(orderService.listOrders(OrderStatus.PLACED)).thenReturn(List.of(TestData.placedOrder(1L)));

        mvc.perform(get("/api/orders").param("status", "PLACED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PLACED"));
    }

    @Test
    void invalidStatusParameterIs400() throws Exception {
        mvc.perform(get("/api/orders").param("status", "EATEN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'EATEN' for parameter 'status'"));
    }

    @Test
    void notifications() throws Exception {
        when(orderService.notificationsFor(1L)).thenReturn(List.of("Order ORD-0001 is ready"));

        mvc.perform(get("/api/orders/1/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(1))
                .andExpect(jsonPath("$.messages[0]").value("Order ORD-0001 is ready"));
    }
}
