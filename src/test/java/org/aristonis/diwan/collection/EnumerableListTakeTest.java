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

import org.aristonis.diwan.collection.exception.DiwanCollectionsCountTooSmallException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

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
    void takeLastOneReturnsTheLastElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.takeLast(1);

        assertEquals(asList(3), result);
    }

    @Test
    void takeLastTwoReturnsTheLastTwoElementsInOrder() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.takeLast(2);

        assertEquals(asList(2, 3), result);
    }

    @Test
    void takeLastMoreThanTheSizeReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.takeLast(5);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void takeLastMaximumIntegerReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.takeLast(Integer.MAX_VALUE);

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
    void takeLastOfAnEmptyListReturnsAnEmptyList() {
        EnumerableList<Integer> list = ints();

        EnumerableList<Integer> result = list.takeLast(3);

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

    @Test
    void takeLastZeroReturnsAnEmptyList() {
        assertEquals(asList(), ints(1, 2, 3).takeLast(0));
    }

    @Test
    void aCountBelowZeroIsRefusedEvenOnAnEmptyList() {
        for (EnumerableList<Integer> list : asList(ints(1, 2, 3), ints())) {
            assertCountRefused("take", -1, () -> list.take(-1));
            assertCountRefused("take", Integer.MIN_VALUE, () -> list.take(Integer.MIN_VALUE));
            assertCountRefused("takeLast", -1, () -> list.takeLast(-1));
            assertCountRefused("skip", -1, () -> list.skip(-1));
        }
    }

    private static void assertCountRefused(String member, int count, Executable call) {
        DiwanCollectionsCountTooSmallException error =
                assertThrows(DiwanCollectionsCountTooSmallException.class, call);

        assertEquals("diwan.collections.COUNT_TOO_SMALL: " + member
                + " count must be at least 0: " + count, error.getMessage());
        assertEquals(count, error.context().get("count"));
    }
}
