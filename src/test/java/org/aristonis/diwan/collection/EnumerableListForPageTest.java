// --- about start ---
// desc: Tests forPage(page, perPage).
// outline: EnumerableListForPageTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;

class EnumerableListForPageTest {

    private static EnumerableList<String> four() {
        return strings("one", "two", "three", "four");
    }

    private static List<String> allFour() {
        return asList("one", "two", "three", "four");
    }

    private static void assertTooSmall(
            DiwanCollectionsException error, int perPage) {
        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("size", perPage), error.context());
        assertEquals(
                "diwan.collections.SIZE_TOO_SMALL: forPage perPage must be at least 1: "
                        + perPage,
                error.getMessage());
    }

    // pages

    @Test
    void forPageZeroGivesTheFirstPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(0, 2);

        assertEquals(asList("one", "two"), result);
    }

    @Test
    void forPageOneGivesTheFirstPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(1, 2);

        assertEquals(asList("one", "two"), result);
    }

    @Test
    void forPageTwoGivesTheSecondPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(2, 2);

        assertEquals(asList("three", "four"), result);
    }

    @Test
    void forPagePastTheEndIsEmpty() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(3, 2);

        assertTrue(result.isEmpty());
    }

    @Test
    void forPageNegativeGivesTheFirstPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(-3, 2);

        assertEquals(asList("one", "two"), result);
    }

    @Test
    void forPageWithALargePageSizeGivesAllElements() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(1, 10);

        assertEquals(allFour(), result);
    }

    @Test
    void forPageGivesAShortLastPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(2, 3);

        assertEquals(asList("four"), result);
    }

    // extremes

    @Test
    void forPageOfTheSmallestPageGivesTheFirstPage() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(Integer.MIN_VALUE, 2);

        assertEquals(asList("one", "two"), result);
    }

    @Test
    void forPageOfTheLargestPageIsEmpty() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(Integer.MAX_VALUE, 2);

        assertTrue(result.isEmpty());
    }

    @Test
    void forPageOfTheLargestPageSizeGivesAllElements() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(1, Integer.MAX_VALUE);

        assertEquals(allFour(), result);
    }

    @Test
    void forPageOfTheLargestPageAndPageSizeIsEmpty() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertTrue(result.isEmpty());
    }

    // result shape

    @Test
    void forPageResultIsReadOnly() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(1, 2);

        assertThrows(UnsupportedOperationException.class, () -> result.add("five"));
    }

    @Test
    void forPageReturnsAnotherInstanceAndLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = four();

        EnumerableList<String> result = list.forPage(1, 10);

        assertNotSame(list, result);
        assertEquals(allFour(), list);
    }

    @Test
    void forPageKeepsNullElements() {
        EnumerableList<String> list = strings("one", null, "three", "four");

        EnumerableList<String> result = list.forPage(1, 2);

        assertEquals(asList("one", null), result);
    }

    @Test
    void forPageOfAnEmptyListIsEmpty() {
        EnumerableList<String> list = EnumerableList.empty();

        EnumerableList<String> result = list.forPage(1, 2);

        assertEquals(Collections.emptyList(), result);
    }

    // errors

    @Test
    void forPageRejectsAPageSizeOfZero() {
        EnumerableList<String> list = four();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(1, 0));

        assertTooSmall(error, 0);
        assertEquals(allFour(), list);
    }

    @Test
    void forPageRejectsANegativePageSize() {
        EnumerableList<String> list = four();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(2, -1));

        assertTooSmall(error, -1);
        assertEquals(allFour(), list);
    }

    @Test
    void forPageRejectsTheSmallestPageSize() {
        EnumerableList<String> list = four();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> list.forPage(1, Integer.MIN_VALUE));

        assertTooSmall(error, Integer.MIN_VALUE);
        assertEquals(allFour(), list);
    }

    @Test
    void forPageRejectsAPageSizeOfZeroOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(1, 0));

        assertTooSmall(error, 0);
        assertTrue(list.isEmpty());
    }

    @Test
    void forPageRejectsANegativePageSizeOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(2, -1));

        assertTooSmall(error, -1);
        assertTrue(list.isEmpty());
    }

    @Test
    void forPageRejectsTheSmallestPageSizeOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> list.forPage(1, Integer.MIN_VALUE));

        assertTooSmall(error, Integer.MIN_VALUE);
        assertTrue(list.isEmpty());
    }

    @Test
    void forPageRejectsAPageSizeOfZeroWithoutReadingTheList() {
        EnumerableList<String> list = new Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(1, 0));

        assertTooSmall(error, 0);
    }

    @Test
    void forPageRejectsANegativePageSizeWithoutReadingTheList() {
        EnumerableList<String> list = new Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.forPage(2, -1));

        assertTooSmall(error, -1);
    }

    @Test
    void forPageRejectsTheSmallestPageSizeWithoutReadingTheList() {
        EnumerableList<String> list = new Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> list.forPage(1, Integer.MIN_VALUE));

        assertTooSmall(error, Integer.MIN_VALUE);
    }

    @Test
    void forPageNeverChecksThePage() {
        EnumerableList<String> list = four();

        EnumerableList<String> low = list.forPage(Integer.MIN_VALUE, 1);
        EnumerableList<String> high = list.forPage(Integer.MAX_VALUE, 1);

        assertEquals(asList("one"), low);
        assertTrue(high.isEmpty());
    }
}
