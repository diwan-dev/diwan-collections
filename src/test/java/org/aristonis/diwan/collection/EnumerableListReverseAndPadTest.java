// --- about start ---
// desc: Tests reverse and pad.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class EnumerableListReverseAndPadTest {

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<Integer> ints(Integer... items) {
        return EnumerableList.of(asList(items));
    }

    // reverse()

    @Test
    void reverseReturnsTheElementsInOppositeOrder() {
        EnumerableList<String> list = strings("zaeed", "alan");

        EnumerableList<String> result = list.reverse();

        assertEquals(asList("alan", "zaeed"), result);
    }

    @Test
    void reverseTwiceGivesTheOriginalOrder() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.reverse().reverse();

        assertEquals(asList("a", "b", "c"), result);
    }

    @Test
    void reverseKeepsNullElementsAtTheirMirroredPosition() {
        EnumerableList<String> list = strings("a", null, "b", "c");

        EnumerableList<String> result = list.reverse();

        assertEquals(asList("c", "b", null, "a"), result);
    }

    @Test
    void reverseLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<String> list = strings("a", "b", "c");

        EnumerableList<String> result = list.reverse();

        assertNotSame(list, result);
        assertEquals(asList("a", "b", "c"), list);
    }

    @Test
    void reverseOfAnEmptyListIsEmpty() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.reverse();

        assertTrue(result.isEmpty());
    }

    @Test
    void reverseOfOneElementIsAnEqualCopy() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> result = list.reverse();

        assertEquals(asList("a"), result);
        assertNotSame(list, result);
    }

    // pad(size, value)

    @Test
    void padWithAPositiveSizeAppendsTheValue() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.pad(5, 0);

        assertEquals(asList(1, 2, 3, 0, 0), result);
    }

    @Test
    void padWithANegativeSizePrependsTheValue() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.pad(-5, 0);

        assertEquals(asList(0, 0, 1, 2, 3), result);
    }

    @Test
    void padToASmallerPositiveSizeGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5);

        EnumerableList<Integer> result = list.pad(3, 0);

        assertEquals(asList(1, 2, 3, 4, 5), result);
        assertNotSame(list, result);
    }

    @Test
    void padToASmallerNegativeSizeGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5);

        EnumerableList<Integer> result = list.pad(-3, 0);

        assertEquals(asList(1, 2, 3, 4, 5), result);
        assertNotSame(list, result);
    }

    @Test
    void padToSizeZeroGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.pad(0, 9);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(list, result);
    }

    @Test
    void padToTheCurrentSizeGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.pad(3, 9);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(list, result);
    }

    @Test
    void padKeepsNullAsThePaddingValue() {
        EnumerableList<String> list = strings("a");

        EnumerableList<String> result = list.pad(3, null);

        assertEquals(asList("a", null, null), result);
    }

    @Test
    void padOfAnEmptyListFillsItWithTheValue() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.pad(2, "x");

        assertEquals(asList("x", "x"), result);
    }

    @Test
    void padOfAnEmptyListToSizeZeroIsEmpty() {
        EnumerableList<String> list = strings();

        EnumerableList<String> result = list.pad(0, "x");

        assertTrue(result.isEmpty());
    }

    @Test
    void padWithANegativeSizeSmallerThanTheListGivesAnEqualCopy() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.pad(-2, 0);

        assertEquals(asList(1, 2, 3), result);
        assertNotSame(list, result);
    }

    @Test
    void padLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        list.pad(5, 0);
        list.pad(-5, 0);

        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void padRejectsTheLargestSizeWithItsCodeAndMessage() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.pad(Integer.MAX_VALUE, 0));

        assertEquals(
                "diwan.collections.PAD_SIZE_TOO_LARGE: pad size 2147483647 is too large",
                error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", Integer.MAX_VALUE), error.context());
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void padRejectsTheSmallestSizeWithItsCodeAndMessage() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.pad(Integer.MIN_VALUE, 0));

        assertEquals(
                "diwan.collections.PAD_SIZE_TOO_LARGE: pad size -2147483648 is too large",
                error.getMessage());
        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", Integer.MIN_VALUE), error.context());
        assertEquals(asList(1, 2, 3), list);
    }

    @Test
    void padOfAnEmptyListRejectsTheLargestSizeWithItsCode() {
        EnumerableList<Integer> list = ints();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.pad(Integer.MAX_VALUE, 0));

        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", Integer.MAX_VALUE), error.context());
        assertTrue(list.isEmpty());
    }

    @Test
    void padOfAnEmptyListRejectsTheSmallestSizeWithItsCode() {
        EnumerableList<Integer> list = ints();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.pad(Integer.MIN_VALUE, 0));

        assertEquals(DiwanCollectionsErrorCode.PAD_SIZE_TOO_LARGE, error.errorCode());
        assertEquals(Map.of("size", Integer.MIN_VALUE), error.context());
        assertTrue(list.isEmpty());
    }
}
