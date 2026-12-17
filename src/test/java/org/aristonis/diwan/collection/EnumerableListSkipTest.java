// --- about start ---
// desc: Tests skip(count).
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSkipTest {

    private static EnumerableList<Integer> oneToSix() {
        return EnumerableList.range(1, 6);
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    @Test
    void skipDropsTheFirstCountElements() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(4);

        assertEquals(asList(5, 6), result);
    }

    @Test
    void skipOneDropsTheFirstElement() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3);

        EnumerableList<Integer> result = list.skip(1);

        assertEquals(asList(2, 3), result);
    }

    @Test
    void skipPastTheSizeGivesEmptyList() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(10);

        assertEquals(asList(), result);
    }

    @Test
    void skipEqualToTheSizeGivesEmptyList() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(6);

        assertEquals(asList(), result);
    }

    @Test
    void skipZeroReturnsAllElements() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(0);

        assertEquals(asList(1, 2, 3, 4, 5, 6), result);
    }

    @Test
    void skipZeroReturnsAnotherInstance() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(0);

        assertNotSame(list, result);
    }

    @Test
    void skipZeroResultIsReadOnly() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(0);

        assertThrows(UnsupportedOperationException.class, () -> result.add(7));
    }

    @Test
    void skipNegativeCountKeepsTheLastElements() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(-2);

        assertEquals(asList(5, 6), result);
    }

    @Test
    void skipMinValueReturnsAllElements() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(Integer.MIN_VALUE);

        assertEquals(asList(1, 2, 3, 4, 5, 6), result);
    }

    @Test
    void skipMaxValueGivesEmptyList() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(Integer.MAX_VALUE);

        assertEquals(asList(), result);
    }

    @Test
    void skipOnEmptyListGivesEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.skip(3);

        assertEquals(asList(), result);
    }

    @Test
    void skipOnEmptyListResultIsReadOnly() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.skip(3);

        assertThrows(UnsupportedOperationException.class, () -> result.add(7));
    }

    @Test
    void skipKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<String> result = list.skip(1);

        assertEquals(asList(null, "b"), result);
    }

    @Test
    void skipResultIsReadOnly() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(4);

        assertThrows(UnsupportedOperationException.class, () -> result.add(7));
    }

    @Test
    void skipResultIsAnotherInstance() {
        EnumerableList<Integer> list = oneToSix();

        EnumerableList<Integer> result = list.skip(4);

        assertNotSame(list, result);
    }

    @Test
    void skipLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = oneToSix();

        list.skip(4);

        assertEquals(asList(1, 2, 3, 4, 5, 6), list);
    }

    @Test
    void skipPassesItsResultToTheResultHookOnce() {
        HookedListFixtures.Counting<Integer> list = HookedListFixtures.counting(1, 2, 3);

        list.skip(1);

        assertEquals(1, list.newListCalls());
    }

    @Test
    void skipPassesTheKeptElementsToTheResultHook() {
        HookedListFixtures.Counting<Integer> list = HookedListFixtures.counting(1, 2, 3);

        list.skip(1);

        assertEquals(asList(asList(2, 3)), list.received());
    }
}
