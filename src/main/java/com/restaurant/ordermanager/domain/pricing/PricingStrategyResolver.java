package com.restaurant.ordermanager.domain.pricing;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Picks the {@link PricingStrategy} for a {@link PricingType} — the "client" side of the
 * Strategy pattern.
 *
 * <p>Spring passes in every bean that implements {@link PricingStrategy}; the resolver indexes
 * them by {@link PricingStrategy#type()}. A new strategy class is therefore picked up
 * automatically, with no {@code switch} to update.
 */
@Component
public class PricingStrategyResolver {

    private final Map<PricingType, PricingStrategy> strategies = new EnumMap<>(PricingType.class);

    public PricingStrategyResolver(List<PricingStrategy> availableStrategies) {
        for (PricingStrategy strategy : availableStrategies) {
            strategies.put(strategy.type(), strategy);
        }
    }

    /** Returns the strategy for {@code type}; {@code null} means STANDARD. */
    public PricingStrategy resolve(PricingType type) {
        PricingType effective = (type != null) ? type : PricingType.STANDARD;
        PricingStrategy strategy = strategies.get(effective);
        if (strategy == null) {
            throw new IllegalStateException("No pricing strategy registered for " + effective);
        }
        return strategy;
    }
}
