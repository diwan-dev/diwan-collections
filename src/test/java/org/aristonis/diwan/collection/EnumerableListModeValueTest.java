// --- about start ---
// desc: Tests mode(value), which returns the most common mapped values of a list.
// outline: Item, Order, Status, Keyed, items
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListModeValueTest {

    private record Item(int foo) {
    }

    private record Order(Status status) {
    }

    private enum Status {
        PAID,
        OPEN
    }

    private static final class Keyed {

        private final int key;
        private final String label;

        Keyed(int key, String label) {
            this.key = key;
            this.label = label;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Keyed && ((Keyed) other).key == key;
        }

        @Override
        public int hashCode() {
            return Objects.hash(key);
        }
    }

    private static EnumerableList<Item> items(int... foos) {
        List<Item> elements = new ArrayList<>();
        for (int foo : foos) {
            elements.add(new Item(foo));
        }
        return EnumerableList.of(elements);
    }

    @Test
    void modeOfMappedValuesReturnsTheMostCommonValue() {
        EnumerableList<Item> list = items(1, 2, 2);

        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertEquals(Arrays.asList(2), result);
    }

    @Test
    void modeOfSingleElementReturnsItsMappedValue() {
        EnumerableList<Item> list = items(1);

        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertEquals(Arrays.asList(1), result);
    }

    @Test
    void modeOfMappedStatusReturnsThePaidStatus() {
        EnumerableList<Order> orders = EnumerableList.of(
                Arrays.asList(new Order(Status.PAID), new Order(Status.OPEN),
                        new Order(Status.PAID)));

        EnumerableList<Status> result = orders.mode(Order::status);

        assertEquals(Arrays.asList(Status.PAID), result);
    }

    @Test
    void modeSkipsNullMappedValues() {
        EnumerableList<Item> list = items(1, 3);

        EnumerableList<Integer> result = list.mode(o -> o.foo == 1 ? null : o.foo);

        assertEquals(Arrays.asList(3), result);
    }

    @Test
    void modeOfOnlyNullMappedValuesIsEmpty() {
        EnumerableList<Item> list = items(1, 2);

        EnumerableList<Object> result = list.mode(o -> null);

        assertEquals(Arrays.asList(), result);
    }

    @Test
    void modeKeepsTheFirstSeenMappedValueOfEachGroup() {
        EnumerableList<Keyed> list = EnumerableList.of(Arrays.asList(
                new Keyed(1, "first"), new Keyed(2, "other"), new Keyed(1, "second")));

        EnumerableList<Keyed> result = list.mode(value -> value);

        assertEquals("first", result.get(0).label);
    }

    @Test
    void modeOrdersTiedValuesByFirstSeen() {
        EnumerableList<Item> list = items(3, 1, 1, 3);

        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertEquals(Arrays.asList(3, 1), result);
    }

    @Test
    void modeTreatsIntegerOneAndLongOneAsDifferentValues() {
        EnumerableList<Object> list = EnumerableList.of(Arrays.asList(1, 1L));

        EnumerableList<Object> result = list.mode(value -> value);

        assertEquals(Arrays.asList(1, 1L), result);
    }

    @Test
    void modeOfSameNumberAsLongGroupsOnlyTheLongValue() {
        EnumerableList<Object> list = EnumerableList.of(Arrays.asList(1, 1L, 1L));

        EnumerableList<Object> result = list.mode(value -> value);

        assertEquals(Arrays.asList(1L), result);
    }

    @Test
    void modeOfEmptyListIsEmpty() {
        EnumerableList<Item> list = items();

        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertEquals(Arrays.asList(), result);
    }

    @Test
    void modeCallsTheCallbackOncePerElement() {
        EnumerableList<Integer> list = HookedListFixtures.ints(4, 5, 6);
        AtomicInteger calls = new AtomicInteger();

        list.mode(value -> {
            calls.incrementAndGet();
            return value;
        });

        assertEquals(3, calls.get());
    }

    @Test
    void modeResultIsReadOnly() {
        EnumerableList<Item> list = items(1, 2);
        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void modeResultIsNotTheReceiver() {
        EnumerableList<Item> list = items(1, 2);

        EnumerableList<Integer> result = list.mode(o -> o.foo);

        assertNotSame(list, result);
    }
}
