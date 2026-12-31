// --- about start ---
// desc: Tests mode() on a plain list.
// outline: first-seen top groups, null skipping, grouping by equals, result shape
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.doubles;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.longs;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnumerableListModeTest {

    private static final int LONG_LIST_SIZE = 1000;
    private static final int LONG_LIST_WINNER_COUNT = 400;

    // top groups

    @Test
    void modeReturnsTheSingleMostCommonElement() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 4, 5);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(4), result);
    }

    @Test
    void modeReturnsAllTiedElementsInFirstSeenOrder() {
        EnumerableList<Integer> list = ints(1, 2, 2, 1);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(1, 2), result);
    }

    @Test
    void modeKeepsFirstSeenOrderWhenTheTieIsNotInSortedOrder() {
        EnumerableList<Integer> list = ints(3, 1, 3, 1, 2);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(3, 1), result);
    }

    @Test
    void modeReturnsTiedDoublesInFirstSeenOrder() {
        EnumerableList<Double> list = doubles(2.5, 2.5, 1.5, 1.5);

        EnumerableList<Double> result = list.mode();

        assertEquals(asList(2.5, 1.5), result);
    }

    @Test
    void modeReturnsTheMoreCommonDoubleOnly() {
        EnumerableList<Double> list = doubles(1.5, 1.5, 2.5);

        EnumerableList<Double> result = list.mode();

        assertEquals(asList(1.5), result);
    }

    @Test
    void modeSeparatesDoublesThatAreCloseButNotEqual() {
        EnumerableList<Double> list = doubles(0.5, 0.7, 0.7);

        EnumerableList<Double> result = list.mode();

        assertEquals(asList(0.7), result);
    }

    @Test
    void modeReturnsEveryElementWhenAllAreDistinct() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.mode();

        assertEquals(asList("a", "b", "c"), result);
    }

    // null elements

    @Test
    void modeSkipsNullElementsThatAreMoreFrequent() {
        EnumerableList<Integer> list = EnumerableList.of(asList(5, null, null));

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(5), result);
    }

    @Test
    void modeSkipsALeadingNullElement() {
        EnumerableList<Integer> list = EnumerableList.of(asList(null, 3));

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(3), result);
    }

    @Test
    void modeOfAnAllNullListIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.of(asList((Integer) null, null));

        EnumerableList<Integer> result = list.mode();

        assertTrue(result.isEmpty());
    }

    @Test
    void modeOfAnEmptyListIsEmpty() {
        EnumerableList<Integer> list = ints();

        EnumerableList<Integer> result = list.mode();

        assertTrue(result.isEmpty());
    }

    @Test
    void modeDoesNotLetTheNumberOfNullsWin() {
        EnumerableList<Integer> list = EnumerableList.of(asList(null, null, null, 1));

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(1), result);
    }

    // grouping by equals

    @Test
    void modeTreatsIntegerOneAndLongOneAsTwoGroups() {
        List<Object> items = new ArrayList<>();
        items.add(Integer.valueOf(1));
        items.add(Long.valueOf(1L));
        EnumerableList<Object> list = EnumerableList.of(items);

        EnumerableList<Object> result = list.mode();

        assertEquals(asList(1, 1L), result);
    }

    @Test
    void modeTreatsTheTextTenAndTheNumberTenAsTwoGroups() {
        List<Object> items = new ArrayList<>();
        items.add("10");
        items.add(10);
        EnumerableList<Object> list = EnumerableList.of(items);

        EnumerableList<Object> result = list.mode();

        assertEquals(asList("10", 10), result);
    }

    @Test
    void modeCountsEqualLongsAsOneGroup() {
        EnumerableList<Long> list = longs(7L, 8L, 7L);

        EnumerableList<Long> result = list.mode();

        assertEquals(asList(7L), result);
    }

    @Test
    void modeKeepsZeroAndNegativeZeroApart() {
        EnumerableList<Double> list = doubles(0.0, -0.0, -0.0);

        EnumerableList<Double> result = list.mode();

        assertEquals(asList(-0.0), result);
    }

    @Test
    void modeGroupsNaNWithNaN() {
        EnumerableList<Double> list = doubles(Double.NaN, Double.NaN, 1.0);

        EnumerableList<Double> result = list.mode();

        assertEquals(asList(Double.NaN), result);
    }

    @Test
    void modeReturnsTheFirstSeenElementOfItsGroup() {
        String first = new String("a");
        String second = new String("a");
        EnumerableList<String> list = EnumerableList.of(asList(first, second));

        EnumerableList<String> result = list.mode();

        assertEquals(1, result.size());
        assertSame(first, result.get(0));
    }

    @Test
    void modeFindsTheWinnerInALongList() {
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < LONG_LIST_SIZE; i++) {
            items.add(i < LONG_LIST_WINNER_COUNT ? 42 : i);
        }
        EnumerableList<Integer> list = EnumerableList.of(items);

        EnumerableList<Integer> result = list.mode();

        assertEquals(asList(42), result);
    }

    // result shape

    @Test
    void modeReturnsAReadOnlyList() {
        EnumerableList<Integer> list = ints(1, 1, 2);

        EnumerableList<Integer> result = list.mode();

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void modeReturnsANewListAndLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.mode();

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void modeOfAFullRangeResultIsStillANewList() {
        EnumerableList<String> list = strings("a", "b");

        EnumerableList<String> result = list.mode();

        assertNotSame(list, result);
        assertEquals(asList("a", "b"), result);
    }
}
