// --- about start ---
// desc: Tests takeUntil(test) and takeWhile(test) on EnumerableList.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnumerableListTakeUntilWhileTest {

    @Test
    void takeUntilStopsBeforeFirstMatchingElement() {
        EnumerableList<Integer> numbers = ints(1, 2, 3, 4);

        EnumerableList<Integer> result = numbers.takeUntil(x -> x == 3);

        assertEquals(asList(1, 2), result);
    }

    @Test
    void takeUntilReturnsAllElementsAsNewListWhenNothingMatches() {
        EnumerableList<Integer> numbers = ints(1, 2, 3, 4);

        EnumerableList<Integer> result = numbers.takeUntil(x -> x == 9);

        assertEquals(asList(1, 2, 3, 4), result);
        assertNotSame(numbers, result);
    }

    @Test
    void takeUntilReturnsEmptyListWhenFirstElementMatches() {
        EnumerableList<Integer> numbers = ints(3, 1, 2);

        EnumerableList<Integer> result = numbers.takeUntil(x -> x == 3);

        assertEquals(asList(), result);
    }

    @Test
    void takeUntilReturnsEmptyListForEmptyReceiver() {
        EnumerableList<Integer> numbers = EnumerableList.empty();

        EnumerableList<Integer> result = numbers.takeUntil(x -> x == 3);

        assertEquals(asList(), result);
    }

    @Test
    void takeUntilCallsTestInListOrderUntilFirstMatch() {
        EnumerableList<Integer> numbers = ints(1, 2, 3, 4, 5);
        List<Integer> seen = new ArrayList<>();

        numbers.takeUntil(x -> {
            seen.add(x);
            return x == 3;
        });

        assertEquals(asList(1, 2, 3), seen);
    }

    @Test
    void takeUntilPassesNullElementToTest() {
        EnumerableList<String> words = strings("a", null, "c");
        List<String> seen = new ArrayList<>();

        words.takeUntil(x -> {
            seen.add(x);
            return "c".equals(x);
        });

        assertEquals(asList("a", null, "c"), seen);
    }

    @Test
    void takeUntilKeepsNullElement() {
        EnumerableList<String> words = strings("a", null, "c");

        EnumerableList<String> result = words.takeUntil(x -> "c".equals(x));

        assertEquals(asList("a", null), result);
    }

    @Test
    void takeUntilPropagatesTestExceptionAndLeavesReceiverUnchanged() {
        EnumerableList<Integer> numbers = ints(1, 2, 3);

        assertThrows(IllegalStateException.class, () -> numbers.takeUntil(x -> {
            throw new IllegalStateException("boom");
        }));

        assertEquals(asList(1, 2, 3), numbers);
    }

    @Test
    void takeUntilResultIsReadOnly() {
        EnumerableList<Integer> result = ints(1, 2, 3, 4).takeUntil(x -> x == 3);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void takeUntilLeavesReceiverUnchanged() {
        EnumerableList<Integer> numbers = ints(1, 2, 3, 4);

        numbers.takeUntil(x -> x == 3);

        assertEquals(asList(1, 2, 3, 4), numbers);
    }

    @Test
    void takeWhileKeepsLeadingRunOfMatchingElements() {
        EnumerableList<Integer> numbers = ints(1, 1, 2, 2, 3, 3);

        EnumerableList<Integer> result = numbers.takeWhile(x -> x == 1);

        assertEquals(asList(1, 1), result);
    }

    @Test
    void takeWhileReturnsEmptyListWhenFirstElementFails() {
        EnumerableList<Integer> numbers = ints(2, 1, 2);

        EnumerableList<Integer> result = numbers.takeWhile(x -> x == 1);

        assertEquals(asList(), result);
    }

    @Test
    void takeWhileReturnsAllElementsAsNewListWhenAllMatch() {
        EnumerableList<Integer> numbers = ints(1, 2, 3);

        EnumerableList<Integer> result = numbers.takeWhile(x -> x < 10);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(numbers, result);
    }

    @Test
    void takeWhileReturnsEmptyListForEmptyReceiver() {
        EnumerableList<Integer> numbers = EnumerableList.empty();

        EnumerableList<Integer> result = numbers.takeWhile(x -> x == 1);

        assertEquals(asList(), result);
    }

    @Test
    void takeWhileCallsTestInListOrderUntilFirstFailure() {
        EnumerableList<Integer> numbers = ints(1, 2, 3, 4, 5);
        List<Integer> seen = new ArrayList<>();

        numbers.takeWhile(x -> {
            seen.add(x);
            return x < 3;
        });

        assertEquals(asList(1, 2, 3), seen);
    }

    @Test
    void takeWhilePassesNullElementToTest() {
        EnumerableList<String> words = strings("a", null, "c");
        List<String> seen = new ArrayList<>();

        words.takeWhile(x -> {
            seen.add(x);
            return x != null;
        });

        assertEquals(asList("a", null), seen);
    }

    @Test
    void takeWhileKeepsNullElement() {
        EnumerableList<String> words = strings("a", null, "c");

        EnumerableList<String> result = words.takeWhile(x -> !"c".equals(x));

        assertEquals(asList("a", null), result);
    }

    @Test
    void takeWhilePropagatesTestExceptionAndLeavesReceiverUnchanged() {
        EnumerableList<Integer> numbers = ints(1, 2, 3);

        assertThrows(IllegalStateException.class, () -> numbers.takeWhile(x -> {
            throw new IllegalStateException("boom");
        }));

        assertEquals(asList(1, 2, 3), numbers);
    }

    @Test
    void takeWhileResultIsReadOnly() {
        EnumerableList<Integer> result = ints(1, 1, 2).takeWhile(x -> x == 1);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void takeWhileLeavesReceiverUnchanged() {
        EnumerableList<Integer> numbers = ints(1, 1, 2, 2);

        numbers.takeWhile(x -> x == 1);

        assertEquals(asList(1, 1, 2, 2), numbers);
    }
}
