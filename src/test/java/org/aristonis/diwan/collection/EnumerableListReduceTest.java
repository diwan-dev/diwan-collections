// --- about start ---
// desc: Tests that reduce folds a list from an initial value and accepts null values.
// outline: EnumerableListReduceTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EnumerableListReduceTest {

    @Test
    void reduceSumsIntegersFromZeroToTheTotal() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        Integer result = list.reduce(0, (carry, x) -> carry + x);

        assertEquals(6, result);
    }

    @Test
    void reduceConcatenatesIntegersFromAnEmptyStringInListOrder() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        String result = list.reduce("", (carry, x) -> carry + x);

        assertEquals("123", result);
    }

    @Test
    void reduceTypesTheResultAsTheInitialValue() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        Long result = list.reduce(0L, (acc, x) -> acc + x);

        assertEquals(Long.valueOf(6L), result);
    }

    @Test
    void reduceReturnsTheInitialObjectItselfForAnEmptyList() {
        AtomicInteger calls = new AtomicInteger();
        Object initial = new Object();
        EnumerableList<Integer> empty = ints();

        Object result = empty.reduce(initial, (carry, x) -> {
            calls.incrementAndGet();
            return carry;
        });

        assertSame(initial, result);
        assertEquals(0, calls.get());
    }

    @Test
    void reducePassesTheCarryThenTheElementInListOrder() {
        List<String> seen = new ArrayList<>();
        EnumerableList<Integer> list = ints(1, 2, 3);

        String result = list.reduce("", (carry, x) -> {
            seen.add(carry + "|" + x);
            return carry + x;
        });

        assertEquals(asList("|1", "1|2", "12|3"), seen);
        assertEquals("123", result);
    }

    @Test
    void reduceAcceptsANullInitialValueAndNullCarry() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        Integer result = list.<Integer>reduce(null, (carry, x) -> carry == null ? x : carry + x);

        assertEquals(6, result);
    }

    @Test
    void reduceReturnsNullWhenTheStepReturnsNullAfterTwoCalls() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> list = ints(1, 2);

        Integer result = list.reduce(5, (carry, x) -> {
            calls.incrementAndGet();
            return null;
        });

        assertNull(result);
        assertEquals(2, calls.get());
    }

    @Test
    void reduceReturnsNullForAnEmptyListWithNullInitialValue() {
        AtomicInteger calls = new AtomicInteger();
        EnumerableList<Integer> empty = ints();

        Integer result = empty.<Integer>reduce(null, (carry, x) -> {
            calls.incrementAndGet();
            return x;
        });

        assertNull(result);
        assertEquals(0, calls.get());
    }

    @Test
    void reducePassesANullElementToTheStep() {
        List<String> seen = new ArrayList<>();
        EnumerableList<String> list = EnumerableList.of(asList("a", null, "b"));

        String result = list.reduce("", (carry, x) -> {
            seen.add(String.valueOf(x));
            return carry + x;
        });

        assertEquals(asList("a", "null", "b"), seen);
        assertEquals("anullb", result);
    }

    @Test
    void reduceAcceptsAStepThatReturnsASubtypeOfTheResultType() {
        EnumerableList<String> list = strings("a", "b");

        CharSequence result = list.reduce((CharSequence) "", (carry, x) -> x);

        assertEquals("b", result);
    }

    @Test
    void reduceThrowsNullPointerExceptionNamingStepWhenStepIsNull() {
        EnumerableList<Integer> list = ints(1);

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> list.reduce(0, null));

        assertEquals("step", error.getMessage());
    }
}
