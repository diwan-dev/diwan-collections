// --- about start ---
// desc: Tests splitIn(groups).
// outline: EnumerableListSplitInTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSplitInTest {

    private static final String MESSAGE_PREFIX =
            "diwan.collections.GROUP_COUNT_TOO_SMALL: splitIn groups must be at least 1: ";

    private static EnumerableList<Integer> range(int from, int to) {
        int[] values = new int[to - from + 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = from + i;
        }
        return ints(values);
    }

    private static void assertGroupsError(
            DiwanCollectionsException error, int groups) {
        assertEquals(DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("groups", groups), error.context());
        assertEquals(MESSAGE_PREFIX + groups, error.getMessage());
    }

    // behavior

    @Test
    void splitInThreeGroupsFillsTheEarlierGroupsFirst() {
        EnumerableList<Integer> list = range(1, 10);

        List<? extends List<Integer>> result = list.splitIn(3);

        assertEquals(3, result.size());
        assertEquals(asList(1, 2, 3, 4), result.get(0));
        assertEquals(asList(5, 6, 7, 8), result.get(1));
        assertEquals(asList(9, 10), result.get(2));
    }

    @Test
    void splitInMoreGroupsThanFitGivesAtMostThatManyGroups() {
        EnumerableList<Integer> list = range(1, 10);

        List<? extends List<Integer>> result = list.splitIn(6);

        assertEquals(5, result.size());
        assertEquals(asList(1, 2), result.get(0));
        assertEquals(asList(3, 4), result.get(1));
        assertEquals(asList(5, 6), result.get(2));
        assertEquals(asList(7, 8), result.get(3));
        assertEquals(asList(9, 10), result.get(4));
    }

    @Test
    void splitInOneGroupGivesOneListWithAllElements() {
        EnumerableList<Integer> list = range(1, 10);

        List<? extends List<Integer>> result = list.splitIn(1);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), result.get(0));
    }

    @Test
    void splitInTheLargestCountGivesOneGroupPerElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        List<? extends List<Integer>> result = list.splitIn(Integer.MAX_VALUE);

        assertEquals(3, result.size());
        assertEquals(asList(1), result.get(0));
        assertEquals(asList(2), result.get(1));
        assertEquals(asList(3), result.get(2));
    }

    @Test
    void splitInKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        List<? extends List<String>> result = list.splitIn(2);

        assertEquals(2, result.size());
        assertEquals(asList("a", null), result.get(0));
        assertEquals(asList("b"), result.get(1));
    }

    @Test
    void splitInOfAnEmptyListGivesNoGroups() {
        EnumerableList<Integer> list = EnumerableList.empty();

        List<? extends List<Integer>> result = list.splitIn(3);

        assertTrue(result.isEmpty());
    }

    // shape

    @Test
    void splitInLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = range(1, 5);

        List<? extends List<Integer>> result = list.splitIn(2);

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 3, 4, 5), list);
    }

    @Test
    void splitInReturnsAReadOnlyOuterList() {
        EnumerableList<Integer> list = range(1, 5);

        @SuppressWarnings("unchecked")
        List<Object> result = (List<Object>) (List<?>) list.splitIn(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(null));
    }

    @Test
    void splitInReturnsReadOnlyInnerLists() {
        EnumerableList<Integer> list = range(1, 5);

        List<? extends List<Integer>> result = list.splitIn(2);

        @SuppressWarnings("unchecked")
        List<Object> first = (List<Object>) (List<?>) result.get(0);
        assertThrows(UnsupportedOperationException.class, () -> first.add(null));
        assertNotSame(list, result.get(0));
    }

    @Test
    void splitInOfAnEmptyListIsReadOnly() {
        EnumerableList<Integer> list = EnumerableList.empty();

        @SuppressWarnings("unchecked")
        List<Object> result = (List<Object>) (List<?>) list.splitIn(3);

        assertThrows(UnsupportedOperationException.class, () -> result.add(null));
        assertNotSame(list, result);
    }

    // errors

    @Test
    void splitInZeroGroupsThrowsWithItsCodeContextAndMessage() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.splitIn(0));

        assertGroupsError(error, 0);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitInMinusOneGroupThrowsWithItsCodeContextAndMessage() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.splitIn(-1));

        assertGroupsError(error, -1);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitInTheSmallestCountThrowsWithItsCodeContextAndMessage() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.splitIn(Integer.MIN_VALUE));

        assertGroupsError(error, Integer.MIN_VALUE);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitInZeroGroupsOnAnEmptyListThrowsInsteadOfReturningEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.splitIn(0));

        assertGroupsError(error, 0);
        assertEquals(Collections.emptyList(), list);
    }

    @Test
    void splitInTheSmallestCountOnAnEmptyListThrowsInsteadOfReturningEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.splitIn(Integer.MIN_VALUE));

        assertGroupsError(error, Integer.MIN_VALUE);
    }

    @Test
    void splitInZeroGroupsOnAnUnreadableListThrowsWithoutReadingIt() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.splitIn(0));

        assertGroupsError(error, 0);
    }

    @Test
    void splitInANegativeCountOnAnUnreadableListThrowsWithoutReadingIt() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.splitIn(Integer.MIN_VALUE));

        assertGroupsError(error, Integer.MIN_VALUE);
    }
}
