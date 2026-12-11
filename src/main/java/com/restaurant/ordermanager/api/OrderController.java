package com.restaurant.ordermanager.api;

import com.restaurant.ordermanager.api.dto.CreateOrderRequest;
import com.restaurant.ordermanager.api.dto.NotificationResponse;
import com.restaurant.ordermanager.api.dto.OrderResponse;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST endpoints for orders (UC-4 ... UC-8). The controller is deliberately thin: validate the
 * input, make one call to the {@link OrderService} facade, convert the result to a DTO.
 *
 * <p>Each lifecycle action has its own endpoint, matching one method of the State pattern.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.placeOrder(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(order.getId()).toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    @GetMapping
    public List<OrderResponse> listOrders(@RequestParam(required = false) OrderStatus status) {
        return orderService.listOrders(status).stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return OrderResponse.from(orderService.getOrder(id));
    }

    @GetMapping("/{id}/notifications")
    public NotificationResponse notifications(@PathVariable Long id) {
        return new NotificationResponse(id, orderService.notificationsFor(id));
    }

    @PostMapping("/{id}/start-preparing")
    public OrderResponse startPreparing(@PathVariable Long id) {
        return OrderResponse.from(orderService.startPreparing(id));
    }

    @PostMapping("/{id}/mark-ready")
    public OrderResponse markReady(@PathVariable Long id) {
        return OrderResponse.from(orderService.markReady(id));
    }

    @PostMapping("/{id}/serve")
    public OrderResponse serve(@PathVariable Long id) {
        return OrderResponse.from(orderService.serve(id));
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        return OrderResponse.from(orderService.cancel(id));
    }
}
