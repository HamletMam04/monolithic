package com.restaurant.ordermanager.domain.order.addon;

/**
 * The add-ons a customer can request. Each constant knows which decorator to wrap an item in,
 * so this enum is the one place that maps "EXTRA_CHEESE" (from the JSON request) to
 * {@link ExtraCheeseDecorator}. Because {@link #decorate} is abstract, a new constant that forgets
 * to implement it does not compile.
 */
public enum AddOn {

    EXTRA_CHEESE("extra cheese") {
        @Override
        public OrderItemComponent decorate(OrderItemComponent item) {
            return new ExtraCheeseDecorator(item);
        }
    },
    EXTRA_SAUCE("extra sauce") {
        @Override
        public OrderItemComponent decorate(OrderItemComponent item) {
            return new ExtraSauceDecorator(item);
        }
    },
    LARGE_SIZE("large") {
        @Override
        public OrderItemComponent decorate(OrderItemComponent item) {
            return new LargeSizeDecorator(item);
        }
    };

    private final String label;

    AddOn(String label) {
        this.label = label;
    }

    /** Wraps {@code item} in this add-on's decorator and returns the new outer object. */
    public abstract OrderItemComponent decorate(OrderItemComponent item);

    public String label() {
        return label;
    }
}
