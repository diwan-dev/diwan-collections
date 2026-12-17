// --- about start ---
// desc: Tests take(count) on an EnumerableList.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnumerableListTakeTest {

    @Test
    void takeTwoReturnsTheFirstTwoElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(2);

        assertEquals(asList(1, 2), result);
    }

    @Test
    void takeZeroReturnsAnEmptyList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(0);

        assertEquals(asList(), result);
    }

    @Test
    void takeMoreThanTheSizeReturnsAllElementsInANewInstance() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(10);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(list, result);
    }

    @Test
    void takeOneReturnsTheFirstElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(1);

        assertEquals(asList(1), result);
    }

    @Test
    void takeNegativeOneReturnsTheLastElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(-1);

        assertEquals(asList(3), result);
    }

    @Test
    void takeNegativeTwoReturnsTheLastTwoElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(-2);

        assertEquals(asList(2, 3), result);
    }

    @Test
    void takeNegativeMoreThanTheSizeReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(-5);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void takeMinimumIntegerReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(Integer.MIN_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void takeMaximumIntegerReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(Integer.MAX_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void takeTwoOfNamesReturnsTheFirstTwoNames() {
        EnumerableList<String> list = strings("ann", "ben", "cat");

        EnumerableList<String> result = list.take(2);

        assertEquals(asList("ann", "ben"), result);
    }

    @Test
    void takePositiveOfAnEmptyListReturnsAnEmptyList() {
        EnumerableList<Integer> list = ints();

        EnumerableList<Integer> result = list.take(3);

        assertEquals(asList(), result);
    }

    @Test
    void takeNegativeOfAnEmptyListReturnsAnEmptyList() {
        EnumerableList<Integer> list = ints();

        EnumerableList<Integer> result = list.take(-3);

        assertEquals(asList(), result);
    }

    @Test
    void takeMaximumIntegerOfTenElementsReturnsAllTenElements() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

        EnumerableList<Integer> result = list.take(Integer.MAX_VALUE);

        assertEquals(asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), result);
    }

    @Test
    void takeTwoKeepsANullElement() {
        EnumerableList<String> list = EnumerableList.of(asList("a", null, "b"));

        EnumerableList<String> result = list.take(2);

        assertEquals(asList("a", null), result);
    }

    @Test
    void takeResultIsReadOnly() {
        EnumerableList<Integer> result = ints(1, 2, 3).take(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void takeResultIsNotTheReceiver() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.take(2);

        assertNotSame(list, result);
    }

    @Test
    void takeLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        list.take(2);

        assertEquals(asList(1, 2, 3), list);
    }
}
