// --- about start ---
// desc: Tests chunk(size).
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

class EnumerableListChunkTest {

    private static final EnumerableList<Integer> ONE_TO_TEN = ints(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

    private static void assertSizeTooSmall(DiwanCollectionsException error, int size) {
        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("size", size), error.context());
        assertEquals(
                "diwan.collections.SIZE_TOO_SMALL: chunk size must be at least 1: " + size,
                error.getMessage());
    }

    @Test
    void chunkSplitsIntoListsOfTheGivenSizeWithAShorterLast() {
        EnumerableList<Integer> list = ONE_TO_TEN;

        EnumerableList<EnumerableList<Integer>> result = list.chunk(3);

        assertEquals(4, result.size());
        assertEquals(asList(1, 2, 3), result.get(0));
        assertEquals(asList(4, 5, 6), result.get(1));
        assertEquals(asList(7, 8, 9), result.get(2));
        assertEquals(asList(10), result.get(3));
    }

    @Test
    void chunkWithTheSizeOfTheListGivesOneList() {
        EnumerableList<Integer> list = ONE_TO_TEN;

        EnumerableList<EnumerableList<Integer>> result = list.chunk(10);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), result.get(0));
    }

    @Test
    void chunkWithASizeLargerThanTheListGivesOneList() {
        EnumerableList<Integer> list = ONE_TO_TEN;

        EnumerableList<EnumerableList<Integer>> result = list.chunk(20);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), result.get(0));
    }

    @Test
    void chunkOfSizeOneGivesSingleElementLists() {
        EnumerableList<Integer> list = ONE_TO_TEN;

        EnumerableList<EnumerableList<Integer>> result = list.chunk(1);

        assertEquals(10, result.size());
        for (int i = 0; i < 10; i++) {
            assertEquals(asList(i + 1), result.get(i));
        }
    }

    @Test
    void chunkOfAnEmptyListIsEmpty() {
        EnumerableList<Integer> list = ints();

        EnumerableList<EnumerableList<Integer>> result = list.chunk(3);

        assertTrue(result.isEmpty());
    }

    @Test
    void chunkOfAnEmptyFactoryListIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<EnumerableList<Integer>> result = list.chunk(3);

        assertTrue(result.isEmpty());
    }

    @Test
    void chunkWithTheLargestSizeOnTenElementsGivesOneList() {
        EnumerableList<Integer> list = ONE_TO_TEN;

        EnumerableList<EnumerableList<Integer>> result = list.chunk(Integer.MAX_VALUE);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), result.get(0));
    }

    @Test
    void chunkWithTheLargestSizeOnThreeElementsGivesOneList() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<EnumerableList<Integer>> result = list.chunk(Integer.MAX_VALUE);

        assertEquals(1, result.size());
        assertEquals(asList(1, 2, 3), result.get(0));
    }

    @Test
    void chunkKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<EnumerableList<String>> result = list.chunk(2);

        assertEquals(2, result.size());
        assertEquals(asList("a", null), result.get(0));
        assertEquals(asList("b"), result.get(1));
    }

    @Test
    void chunkLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);

        EnumerableList<EnumerableList<Integer>> result = list.chunk(3);

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 3, 4), list);
    }

    @Test
    void chunkReturnsAReadOnlyOuterList() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);

        EnumerableList<EnumerableList<Integer>> result = list.chunk(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(ints(9)));
    }

    @Test
    void chunkReturnsReadOnlyInnerListsThatAreDifferentObjects() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);

        EnumerableList<EnumerableList<Integer>> result = list.chunk(2);

        assertNotSame(result.get(0), result.get(1));
        assertNotSame(list, result.get(0));
        assertThrows(UnsupportedOperationException.class, () -> result.get(0).add(9));
        assertThrows(UnsupportedOperationException.class, () -> result.get(1).add(9));
    }

    @Test
    void chunkOfSizeZeroThrowsSizeTooSmall() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(0));

        assertSizeTooSmall(error, 0);
    }

    @Test
    void chunkOfNegativeSizeThrowsSizeTooSmall() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(-1));

        assertSizeTooSmall(error, -1);
    }

    @Test
    void chunkOfTheSmallestSizeThrowsSizeTooSmall() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.chunk(Integer.MIN_VALUE));

        assertSizeTooSmall(error, Integer.MIN_VALUE);
    }

    @Test
    void chunkOfSizeZeroOnAnEmptyFactoryListThrowsSizeTooSmall() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(0));

        assertSizeTooSmall(error, 0);
    }

    @Test
    void chunkOfSizeZeroOnAnEmptyListThrowsSizeTooSmall() {
        EnumerableList<Integer> list = ints();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(0));

        assertSizeTooSmall(error, 0);
    }

    @Test
    void chunkOfNegativeSizeOnAnUnreadableListThrowsWithoutReadingIt() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(-1));

        assertSizeTooSmall(error, -1);
    }

    @Test
    void chunkOfSizeZeroOnAnUnreadableListThrowsWithoutReadingIt() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.chunk(0));

        assertSizeTooSmall(error, 0);
    }

    @Test
    void chunkOfTheSmallestSizeOnAnUnreadableListThrowsWithoutReadingIt() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> list.chunk(Integer.MIN_VALUE));

        assertSizeTooSmall(error, Integer.MIN_VALUE);
    }
}
