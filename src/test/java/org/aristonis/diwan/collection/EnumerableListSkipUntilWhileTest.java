// --- about start ---
// desc: Tests skipUntil(test) and skipWhile(test).
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSkipUntilWhileTest {

    @Test
    void skipUntilDropsElementsBeforeTheFirstMatch() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipUntil(x -> x == 3);

        assertEquals(asList(3, 3, 4, 4), result);
    }

    @Test
    void skipUntilReturnsEmptyListWhenNothingMatches() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipUntil(x -> x == 9);

        assertEquals(asList(), result);
    }

    @Test
    void skipUntilReturnsWholeListWhenFirstElementMatches() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipUntil(x -> x == 1);

        assertEquals(asList(1, 1, 2, 2, 3, 3, 4, 4), result);
    }

    @Test
    void skipUntilCallsTestInListOrderUntilTheFirstMatch() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4, 5);
        List<Integer> seen = new ArrayList<>();

        list.skipUntil(x -> {
            seen.add(x);
            return x == 2;
        });

        assertEquals(asList(1, 2), seen);
    }

    @Test
    void skipUntilOnEmptyListReturnsEmptyList() {
        EnumerableList<Integer> list = HookedListFixtures.ints();

        EnumerableList<Integer> result = list.skipUntil(x -> x == 1);

        assertEquals(asList(), result);
    }

    @Test
    void skipUntilKeepsNullElementsAfterTheMatch() {
        EnumerableList<String> list = HookedListFixtures.strings(null, "a", null, "b");

        EnumerableList<String> result = list.skipUntil("a"::equals);

        assertEquals(asList("a", null, "b"), result);
    }

    @Test
    void skipUntilPassesTheTestExceptionThrough() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> list.skipUntil(x -> {
                    throw new IllegalStateException("boom");
                }));

        assertEquals("boom", thrown.getMessage());
    }

    @Test
    void skipUntilResultIsReadOnly() {
        EnumerableList<Integer> result = HookedListFixtures.ints(1, 2, 3).skipUntil(x -> x == 2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void skipUntilResultIsNotTheReceiver() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        EnumerableList<Integer> result = list.skipUntil(x -> x == 1);

        assertNotSame(list, result);
    }

    @Test
    void skipUntilLeavesReceiverUnchanged() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4);

        list.skipUntil(x -> x == 3);

        assertEquals(asList(1, 2, 3, 4), list);
    }

    @Test
    void skipWhileDropsTheLeadingRunOfMatches() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipWhile(x -> x == 1);

        assertEquals(asList(2, 2, 3, 3, 4, 4), result);
    }

    @Test
    void skipWhileReturnsWholeListWhenFirstElementFails() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipWhile(x -> x == 2);

        assertEquals(asList(1, 1, 2, 2, 3, 3, 4, 4), result);
    }

    @Test
    void skipWhileReturnsEmptyListWhenTestIsAlwaysTrue() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 2, 3, 3, 4, 4);

        EnumerableList<Integer> result = list.skipWhile(x -> true);

        assertEquals(asList(), result);
    }

    @Test
    void skipWhileCallsTestInListOrderUntilTheFirstFailure() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4, 5);
        List<Integer> seen = new ArrayList<>();

        list.skipWhile(x -> {
            seen.add(x);
            return x < 2;
        });

        assertEquals(asList(1, 2), seen);
    }

    @Test
    void skipWhileOnEmptyListReturnsEmptyList() {
        EnumerableList<Integer> list = HookedListFixtures.ints();

        EnumerableList<Integer> result = list.skipWhile(x -> x == 1);

        assertEquals(asList(), result);
    }

    @Test
    void skipWhileKeepsNullElementsAfterTheFirstFailure() {
        EnumerableList<String> list = HookedListFixtures.strings(null, null, "a", null);

        EnumerableList<String> result = list.skipWhile(x -> x == null);

        assertEquals(asList("a", null), result);
    }

    @Test
    void skipWhilePassesTheTestExceptionThrough() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> list.skipWhile(x -> {
                    throw new IllegalStateException("boom");
                }));

        assertEquals("boom", thrown.getMessage());
    }

    @Test
    void skipWhileResultIsReadOnly() {
        EnumerableList<Integer> result = HookedListFixtures.ints(1, 2, 3).skipWhile(x -> x == 1);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void skipWhileResultIsNotTheReceiver() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        EnumerableList<Integer> result = list.skipWhile(x -> x == 9);

        assertNotSame(list, result);
    }

    @Test
    void skipWhileLeavesReceiverUnchanged() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 1, 2, 3);

        list.skipWhile(x -> x == 1);

        assertEquals(asList(1, 1, 2, 3), list);
    }
}
