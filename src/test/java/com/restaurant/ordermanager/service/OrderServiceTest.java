package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.TestData;
import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.exception.InvalidStateTransitionException;
import com.restaurant.ordermanager.domain.exception.MenuItemNotFoundException;
import com.restaurant.ordermanager.domain.exception.OrderNotFoundException;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.notification.NotificationLog;
import com.restaurant.ordermanager.domain.notification.OrderEventPublisher;
import com.restaurant.ordermanager.domain.notification.OrderStatusChangedEvent;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.order.addon.AddOn;
import com.restaurant.ordermanager.domain.pricing.BulkOrderPricing;
import com.restaurant.ordermanager.domain.pricing.HappyHourPricing;
import com.restaurant.ordermanager.domain.pricing.LoyaltyPricing;
import com.restaurant.ordermanager.domain.pricing.PricingStrategyResolver;
import com.restaurant.ordermanager.domain.pricing.PricingType;
import com.restaurant.ordermanager.domain.pricing.StandardPricing;
import com.restaurant.ordermanager.domain.repository.MenuItemRepository;
import com.restaurant.ordermanager.domain.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Facade pattern: tests that {@link OrderService} coordinates its collaborators correctly.
 *
 * <p>The repositories, publisher and notification log are Mockito mocks, so no Spring context or
 * database is started. We tell each mock what to return ({@code when(...).thenReturn(...)}) and then
 * check which calls the service made ({@code verify(...)}). The pricing resolver is real because it
 * is pure logic.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private MenuItemRepository menuItemRepository;
    @Mock
    private OrderEventPublisher eventPublisher;
    @Mock
    private NotificationLog notificationLog;

    private OrderService service;

    private final MenuItem burger = TestData.burger();   // id 1, 9.00
    private final MenuItem cola = TestData.cola();       // id 4, 2.50

    @BeforeEach
    void setUp() {
        PricingStrategyResolver resolver = new PricingStrategyResolver(List.of(
                new StandardPricing(), new HappyHourPricing(), new LoyaltyPricing(), new BulkOrderPricing()));
        service = new OrderService(orderRepository, menuItemRepository, resolver, eventPublisher, notificationLog);
    }

    private static PlaceOrderCommand command(PricingType pricing, PlaceOrderCommand.Line... lines) {
        return new PlaceOrderCommand(5, "Ana", pricing, List.of(lines));
    }

    private static PlaceOrderCommand.Line line(long itemId, int quantity, AddOn... addOns) {
        return new PlaceOrderCommand.Line(itemId, quantity, Set.of(addOns));
    }

    @Nested
    class PlaceOrder {

        @BeforeEach
        void menu() {
            // lenient: not every test in this group looks up both items
            lenient().when(menuItemRepository.findById(1L)).thenReturn(Optional.of(burger));
            lenient().when(menuItemRepository.findById(4L)).thenReturn(Optional.of(cola));
            // save() returns the same order it was given, like a real repository
            lenient().when(orderRepository.save(any(Order.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        @DisplayName("builds, prices, saves and announces a new order")
        void placesOrder() {
            Order order = service.placeOrder(command(PricingType.HAPPY_HOUR,
                    line(1, 2, AddOn.EXTRA_CHEESE, AddOn.LARGE_SIZE), line(4, 2)));

            assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
            assertThat(order.getLines()).hasSize(2);
            assertThat(order.getLines().get(0).getUnitPrice()).isEqualByComparingTo("12.50");
            assertThat(order.getSubtotal()).isEqualByComparingTo("30.00");
            assertThat(order.getDiscount()).isEqualByComparingTo("1.00");
            assertThat(order.getTotal()).isEqualByComparingTo("29.00");

            verify(orderRepository).save(order);
            ArgumentCaptor<OrderStatusChangedEvent> event = ArgumentCaptor.forClass(OrderStatusChangedEvent.class);
            verify(eventPublisher).publish(event.capture());
            assertThat(event.getValue().from()).isNull();
            assertThat(event.getValue().to()).isEqualTo(OrderStatus.PLACED);
            assertThat(event.getValue().orderNumber()).isEqualTo(order.getOrderNumber());
        }

        @Test
        void unknownMenuItemIsRejectedBeforeSaving() {
            when(menuItemRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.placeOrder(command(PricingType.STANDARD, line(99, 1))))
                    .isInstanceOf(MenuItemNotFoundException.class)
                    .hasMessageContaining("99");

            verify(orderRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void unavailableMenuItemIsRejected() {
            cola.setAvailable(false);

            assertThatThrownBy(() -> service.placeOrder(command(PricingType.STANDARD, line(4, 1))))
                    .isInstanceOf(InvalidOrderException.class)
                    .hasMessageContaining("not available");

            verify(orderRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void addOnNotAllowedForItemIsRejected() {
            assertThatThrownBy(() -> service.placeOrder(command(PricingType.STANDARD,
                    line(4, 1, AddOn.EXTRA_CHEESE))))
                    .isInstanceOf(InvalidOrderException.class)
                    .hasMessageContaining("EXTRA_CHEESE")
                    .hasMessageContaining("Cola");

            verifyNoInteractions(eventPublisher);
        }

        @Test
        void missingPricingTypeUsesStandard() {
            Order order = service.placeOrder(command(null, line(1, 1)));

            assertThat(order.getPricingType()).isEqualTo(PricingType.STANDARD);
            assertThat(order.getTotal()).isEqualByComparingTo("9.00");
        }
    }

    @Nested
    class Transitions {

        private Order order;

        @BeforeEach
        void existingOrder() {
            order = TestData.placedOrder(10L);
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        }

        @Test
        @DisplayName("an allowed transition is saved and announced with from/to")
        void allowedTransition() {
            when(orderRepository.save(order)).thenReturn(order);

            Order result = service.startPreparing(10L);

            assertThat(result.getStatus()).isEqualTo(OrderStatus.PREPARING);
            verify(orderRepository).save(order);
            ArgumentCaptor<OrderStatusChangedEvent> event = ArgumentCaptor.forClass(OrderStatusChangedEvent.class);
            verify(eventPublisher).publish(event.capture());
            assertThat(event.getValue().from()).isEqualTo(OrderStatus.PLACED);
            assertThat(event.getValue().to()).isEqualTo(OrderStatus.PREPARING);
            assertThat(event.getValue().orderId()).isEqualTo(10L);
        }

        @Test
        @DisplayName("an illegal transition is NOT saved and NOT announced")
        void illegalTransition() {
            assertThatThrownBy(() -> service.serve(10L)).isInstanceOf(InvalidStateTransitionException.class);

            assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
            verify(orderRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void fullLifecycleThroughTheFacade() {
            when(orderRepository.save(order)).thenReturn(order);

            service.startPreparing(10L);
            service.markReady(10L);
            Order served = service.serve(10L);

            assertThat(served.getStatus()).isEqualTo(OrderStatus.SERVED);
        }

        @Test
        void cancel() {
            when(orderRepository.save(order)).thenReturn(order);

            assertThat(service.cancel(10L).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        }
    }

    @Nested
    class Queries {

        @Test
        void unknownOrderThrowsNotFound() {
            when(orderRepository.findById(42L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getOrder(42L))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessage("Order 42 not found");
        }

        @Test
        void listWithoutStatusReturnsAll() {
            List<Order> all = List.of(TestData.placedOrder(1L));
            when(orderRepository.findAll()).thenReturn(all);

            assertThat(service.listOrders(null)).isEqualTo(all);
            verify(orderRepository, never()).findByStatus(any());
        }

        @Test
        void listWithStatusFilters() {
            when(orderRepository.findByStatus(OrderStatus.READY)).thenReturn(List.of());

            assertThat(service.listOrders(OrderStatus.READY)).isEmpty();
            verify(orderRepository, never()).findAll();
        }

        @Test
        void notificationsForExistingOrder() {
            when(orderRepository.findById(3L)).thenReturn(Optional.of(TestData.placedOrder(3L)));
            when(notificationLog.forOrder(3L)).thenReturn(List.of("Order ORD-0003 is ready"));

            assertThat(service.notificationsFor(3L)).containsExactly("Order ORD-0003 is ready");
        }

        @Test
        void notificationsForUnknownOrderThrowsNotFound() {
            when(orderRepository.findById(3L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.notificationsFor(3L)).isInstanceOf(OrderNotFoundException.class);
            verifyNoInteractions(notificationLog);
        }
    }
}
