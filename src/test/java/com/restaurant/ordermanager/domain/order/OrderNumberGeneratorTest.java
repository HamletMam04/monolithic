package com.restaurant.ordermanager.domain.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Singleton pattern: one instance, sequential numbers, unique under concurrency. */
class OrderNumberGeneratorTest {

    private final OrderNumberGenerator generator = OrderNumberGenerator.getInstance();

    @Test
    @DisplayName("getInstance() always returns the same object")
    void singleInstance() {
        assertThat(OrderNumberGenerator.getInstance()).isSameAs(OrderNumberGenerator.getInstance());
    }

    @Test
    @DisplayName("the constructor is private, so nobody else can create an instance")
    void constructorIsPrivate() {
        Constructor<?>[] constructors = OrderNumberGenerator.class.getDeclaredConstructors();

        assertThat(constructors).hasSize(1);
        assertThat(Modifier.isPrivate(constructors[0].getModifiers())).isTrue();
    }

    @Test
    @DisplayName("numbers have the format ORD-0001 and go up by one")
    void numbersAreSequentialAndFormatted() {
        // The counter is shared by the whole JVM (that is the point of a Singleton), and other
        // tests also create orders, so we compare two consecutive numbers instead of expecting 0001.
        String first = generator.next();
        String second = generator.next();

        assertThat(first).matches("ORD-\\d{4,}");
        assertThat(numberOf(second)).isEqualTo(numberOf(first) + 1);
    }

    private static long numberOf(String orderNumber) {
        return Long.parseLong(orderNumber.substring("ORD-".length()));
    }

    @Test
    @DisplayName("1000 numbers requested from 8 threads at once are all unique (NFR-9)")
    void uniqueUnderConcurrency() throws Exception {
        Set<String> numbers = ConcurrentHashMap.newKeySet();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Future<?>> futures = IntStream.range(0, 1000)
                    .<Future<?>>mapToObj(i -> pool.submit(() -> numbers.add(generator.next())))
                    .toList();
            for (Future<?> future : futures) {
                future.get();
            }
        }

        assertThat(numbers).hasSize(1000);
    }
}
