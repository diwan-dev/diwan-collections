// --- about start ---
// desc: Tests split into a number of groups.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSplitTest {

    private static EnumerableList<Integer> oneToTen() {
        return ints(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    }

    private static void assertSplit(
            java.util.List<java.util.List<Integer>> expected,
            EnumerableList<EnumerableList<Integer>> result) {
        assertEquals(expected.size(), result.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), result.get(i));
        }
    }

    private static void assertGroupCountError(
            DiwanCollectionsException error, int groups) {
        assertEquals(DiwanCollectionsErrorCode.GROUP_COUNT_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("groups", groups), error.context());
        assertEquals(
                "diwan.collections.GROUP_COUNT_TOO_SMALL: split groups must be at least 1: "
                        + groups,
                error.getMessage());
    }

    @Test
    void splitSpreadsTenElementsOverThreeGroupsWithTheExtraInTheFirst() {
        EnumerableList<Integer> list = oneToTen();

        EnumerableList<EnumerableList<Integer>> result = list.split(3);

        assertSplit(
                asList(asList(1, 2, 3, 4), asList(5, 6, 7), asList(8, 9, 10)), result);
    }

    @Test
    void splitSpreadsTenElementsOverSixGroupsWithTwoSingles() {
        EnumerableList<Integer> list = oneToTen();

        EnumerableList<EnumerableList<Integer>> result = list.split(6);

        assertSplit(
                asList(
                        asList(1, 2),
                        asList(3, 4),
                        asList(5, 6),
                        asList(7, 8),
                        asList(9),
                        asList(10)),
                result);
    }

    @Test
    void splitIntoTwoGroupsOfOneElementGivesOneGroup() {
        EnumerableList<String> list = strings("a");

        EnumerableList<EnumerableList<String>> result = list.split(2);

        assertEquals(1, result.size());
        assertEquals(asList("a"), result.get(0));
    }

    @Test
    void splitIntoOneGroupGivesOneListOfAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.split(1);

        assertSplit(asList(asList(1, 2, 3)), result);
    }

    @Test
    void splitIntoMoreGroupsThanElementsGivesOneListPerElementAndNoEmptyList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.split(5);

        assertSplit(asList(asList(1), asList(2), asList(3)), result);
    }

    @Test
    void splitIntoTheLargestGroupCountGivesOneListPerElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.split(Integer.MAX_VALUE);

        assertSplit(asList(asList(1), asList(2), asList(3)), result);
    }

    @Test
    void splitOfAnEmptyListGivesAnEmptyResult() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<EnumerableList<Integer>> result = list.split(3);

        assertTrue(result.isEmpty());
    }

    @Test
    void splitKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<EnumerableList<String>> result = list.split(2);

        assertEquals(2, result.size());
        assertEquals(asList("a", null), result.get(0));
        assertEquals(asList("b"), result.get(1));
    }

    @Test
    void splitReturnsReadOnlyOuterAndInnerLists() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.split(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(ints(4)));
        assertThrows(UnsupportedOperationException.class, () -> result.get(0).add(4));
    }

    @Test
    void splitLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.split(2);

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitRejectsZeroGroupsOnANonEmptyList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(0));

        assertGroupCountError(error, 0);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitRejectsNegativeGroupsOnANonEmptyList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(-1));

        assertGroupCountError(error, -1);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitRejectsTheSmallestGroupCountOnANonEmptyList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.split(Integer.MIN_VALUE));

        assertGroupCountError(error, Integer.MIN_VALUE);
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void splitRejectsZeroGroupsOnAnEmptyListBeforeTheEmptyShortcut() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(0));

        assertGroupCountError(error, 0);
    }

    @Test
    void splitRejectsNegativeGroupsOnAnEmptyListBeforeTheEmptyShortcut() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(-1));

        assertGroupCountError(error, -1);
    }

    @Test
    void splitRejectsTheSmallestGroupCountOnAnEmptyListBeforeTheEmptyShortcut() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.split(Integer.MIN_VALUE));

        assertGroupCountError(error, Integer.MIN_VALUE);
    }

    @Test
    void splitRejectsZeroGroupsWithoutReadingAnUnreadableList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(0));

        assertGroupCountError(error, 0);
    }

    @Test
    void splitRejectsNegativeGroupsWithoutReadingAnUnreadableList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.split(-1));

        assertGroupCountError(error, -1);
    }

    @Test
    void splitRejectsTheSmallestGroupCountWithoutReadingAnUnreadableList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.split(Integer.MIN_VALUE));

        assertGroupCountError(error, Integer.MIN_VALUE);
    }
}
