package com.restaurant.ordermanager.service;

import com.restaurant.ordermanager.domain.exception.MenuItemNotFoundException;
import com.restaurant.ordermanager.domain.exception.OrderNotFoundException;
import com.restaurant.ordermanager.domain.menu.MenuItem;
import com.restaurant.ordermanager.domain.notification.NotificationLog;
import com.restaurant.ordermanager.domain.notification.OrderStatusChangedEvent;
import com.restaurant.ordermanager.domain.order.Order;
import com.restaurant.ordermanager.domain.order.OrderBuilder;
import com.restaurant.ordermanager.domain.order.OrderStatus;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import com.restaurant.ordermanager.domain.repository.MenuItemRepository;
import com.restaurant.ordermanager.domain.repository.OrderRepository;
import com.restaurant.ordermanager.domain.pricing.PricingStrategyResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Consumer;

/**
 * <b>Design pattern: Facade.</b>
 *
 * <p>Placing an order involves repositories (Repository), add-on decorators (Decorator), a
 * pricing strategy (Strategy), the order builder (Builder) with the number generator
 * (Singleton), the order's lifecycle (State) and notifications (Observer). This class hides all of
 * that behind one simple method per use case, so the controller makes one call and knows nothing
 * about the subsystems.
 *
 * <p>Each public method is one use case and one database transaction ({@code @Transactional}):
 * if anything throws, all database changes in that method are rolled back. Notifications go
 * through {@link AfterCommitEventPublisher}, so observers only hear about changes that were
 * actually committed.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;
    private final PricingStrategyResolver pricingStrategyResolver;
    private final AfterCommitEventPublisher eventPublisher;
    private final NotificationLog notificationLog;

    // Constructor injection: dependencies are explicit, final, and easy to replace with mocks.
    public OrderService(OrderRepository orderRepository,
                        MenuItemRepository menuItemRepository,
                        PricingStrategyResolver pricingStrategyResolver,
                        AfterCommitEventPublisher eventPublisher,
                        NotificationLog notificationLog) {
        this.orderRepository = orderRepository;
        this.menuItemRepository = menuItemRepository;
        this.pricingStrategyResolver = pricingStrategyResolver;
        this.eventPublisher = eventPublisher;
        this.notificationLog = notificationLog;
    }

    // ---- UC-4: place order ---------------------------------------------------------------------

    @Transactional
    public Order placeOrder(PlaceOrderCommand command) {
        OrderBuilder builder = new OrderBuilder()
                .table(command.tableNumber())
                .customer(command.customerName())
                .pricing(pricingStrategyResolver.resolve(command.pricingType()));

        for (PlaceOrderCommand.Line line : command.lines()) {
            builder.line(toOrderItem(line), line.quantity());
        }

        Order saved = orderRepository.save(builder.build());
        eventPublisher.publish(OrderStatusChangedEvent.placed(saved));
        return saved;
    }

    /** Loads the menu item; the item itself checks the rules and builds the decorator chain. */
    private OrderItemComponent toOrderItem(PlaceOrderCommand.Line line) {
        MenuItem menuItem = menuItemRepository.findById(line.menuItemId())
                .orElseThrow(() -> new MenuItemNotFoundException(line.menuItemId()));
        return menuItem.toOrderItem(line.addOns());
    }

    // ---- UC-8: queries -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Order getOrder(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    /** {@code status == null} means all orders. */
    @Transactional(readOnly = true)
    public List<Order> listOrders(OrderStatus status) {
        return (status == null) ? orderRepository.findAll() : orderRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<String> notificationsFor(Long orderId) {
        getOrder(orderId);   // 404 if the order does not exist
        return notificationLog.forOrder(orderId);
    }

    // ---- UC-5, UC-6, UC-7: lifecycle transitions (State pattern) -------------------------------

    @Transactional
    public Order startPreparing(Long id) {
        return changeStatus(id, Order::startPreparing);
    }

    @Transactional
    public Order markReady(Long id) {
        return changeStatus(id, Order::markReady);
    }

    @Transactional
    public Order serve(Long id) {
        return changeStatus(id, Order::serve);
    }

    @Transactional
    public Order cancel(Long id) {
        return changeStatus(id, Order::cancel);
    }

    /**
     * Shared steps of every transition: load, apply the action (the order's State object decides
     * whether it is allowed), save, and schedule the notification for after the commit. If the
     * action throws {@code InvalidStateTransitionException}, nothing is saved and nobody is notified.
     */
    private Order changeStatus(Long id, Consumer<Order> action) {
        Order order = getOrder(id);
        OrderStatus previous = order.getStatus();
        action.accept(order);
        Order saved = orderRepository.save(order);
        eventPublisher.publish(OrderStatusChangedEvent.transition(saved, previous));
        return saved;
    }
}
