// --- about start ---
// desc: Tests every(test) on a plain list.
// outline: all-pass and first-fail results, early stop, empty list, null elements
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EnumerableListEveryTest {

    // results

    @Test
    void everyReturnsTrueWhenEveryElementPasses() {
        EnumerableList<Integer> list = ints(18, 20, 20);

        boolean result = list.every(a -> a >= 18);

        assertTrue(result);
    }

    @Test
    void everyReturnsFalseWhenAnElementFails() {
        EnumerableList<Integer> list = ints(18, 20, 20);

        boolean result = list.every(a -> a >= 20);

        assertFalse(result);
    }

    @Test
    void everyReturnsTrueOnAnEmptyListForAPredicateThatAlwaysFails() {
        EnumerableList<Integer> list = ints();

        boolean result = list.every(x -> false);

        assertTrue(result);
    }

    @Test
    void everyPassesNullElementsToThePredicate() {
        EnumerableList<Integer> list = EnumerableList.of(asList((Integer) null, null));

        boolean result = list.every(x -> x == null);

        assertTrue(result);
    }

    // early stop

    @Test
    void everyStopsCallingThePredicateAtTheFirstFailure() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);
        AtomicInteger calls = new AtomicInteger();

        boolean result = list.every(x -> {
            calls.incrementAndGet();
            return x < 3;
        });

        assertFalse(result);
        assertEquals(3, calls.get());
    }

    @Test
    void everyCallsThePredicateOnceForEveryElementWhenOnlyTheLastFails() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);
        AtomicInteger calls = new AtomicInteger();

        boolean result = list.every(x -> {
            calls.incrementAndGet();
            return x < 4;
        });

        assertFalse(result);
        assertEquals(list.size(), calls.get());
    }

    @Test
    void everyReturnsFalseForAOneElementListThatFailsAfterOneCall() {
        EnumerableList<Integer> list = ints(5);
        AtomicInteger calls = new AtomicInteger();

        boolean result = list.every(x -> {
            calls.incrementAndGet();
            return x < 0;
        });

        assertFalse(result);
        assertEquals(1, calls.get());
    }

    @Test
    void everyStopsAfterTheFirstElementWhenItFails() {
        EnumerableList<Integer> list = ints(9, 1, 1, 1);
        AtomicInteger calls = new AtomicInteger();

        boolean result = list.every(x -> {
            calls.incrementAndGet();
            return x < 5;
        });

        assertFalse(result);
        assertEquals(1, calls.get());
    }
}
