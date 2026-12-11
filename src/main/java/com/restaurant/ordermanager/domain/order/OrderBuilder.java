package com.restaurant.ordermanager.domain.order;

import com.restaurant.ordermanager.domain.exception.InvalidOrderException;
import com.restaurant.ordermanager.domain.order.addon.OrderItemComponent;
import com.restaurant.ordermanager.domain.pricing.PricingResult;
import com.restaurant.ordermanager.domain.pricing.PricingStrategy;
import com.restaurant.ordermanager.domain.pricing.StandardPricing;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>Design pattern: Builder.</b>
 *
 * <p>An order has required parts (table, at least one line), optional parts (customer name,
 * pricing strategy) and derived parts (order number, subtotal/discount/total, initial status).
 * A constructor with all of them would be long and easy to call wrongly. The builder lets the
 * caller set parts one by one with readable method names, and {@link #build()} checks every rule
 * once and computes the derived parts, so an invalid {@link Order} can never exist.
 *
 * <pre>{@code
 * Order order = new OrderBuilder()
 *         .table(5)
 *         .customer("Ana")
 *         .line(burgerWithCheese, 2)
 *         .pricing(loyaltyPricing)
 *         .build();
 * }</pre>
 *
 * A builder is used for one order only; it is not thread-safe and is not a Spring bean.
 */
public class OrderBuilder {

    public static final int MIN_TABLE = 1;
    public static final int MAX_TABLE = 50;

    private Integer tableNumber;
    private String customerName;
    private final List<OrderLine> lines = new ArrayList<>();
    private PricingStrategy pricingStrategy;

    public OrderBuilder table(int tableNumber) {
        this.tableNumber = tableNumber;
        return this;     // returning "this" is what makes the calls chainable
    }

    public OrderBuilder customer(String customerName) {
        this.customerName = (customerName == null || customerName.isBlank()) ? null : customerName.trim();
        return this;
    }

    /** Adds a line for a (possibly decorated) item; the item's price is frozen into the line. */
    public OrderBuilder line(OrderItemComponent item, int quantity) {
        lines.add(new OrderLine(item, quantity));
        return this;
    }

    public OrderBuilder pricing(PricingStrategy pricingStrategy) {
        this.pricingStrategy = pricingStrategy;
        return this;
    }

    public Order build() {
        if (tableNumber == null) {
            throw new InvalidOrderException("Table number is required");
        }
        if (tableNumber < MIN_TABLE || tableNumber > MAX_TABLE) {
            throw new InvalidOrderException(
                    "Table number must be between " + MIN_TABLE + " and " + MAX_TABLE);
        }
        if (lines.isEmpty()) {
            throw new InvalidOrderException("An order needs at least one line");
        }
        PricingStrategy strategy = (pricingStrategy != null) ? pricingStrategy : new StandardPricing();
        PricingResult pricing = strategy.calculate(lines);
        String orderNumber = OrderNumberGenerator.getInstance().next();

        return new Order(orderNumber, tableNumber, customerName, strategy.type(), lines, pricing);
    }
}
