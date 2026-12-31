// --- about start ---
// desc: Tests nth(step) and nth(step, offset): every n-th element, offsets and step errors.
// outline: positive offsets, negative offsets, extreme values, result shape, step errors
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures.Unreadable;
import org.junit.jupiter.api.Test;

class EnumerableListNthTest {

    private static EnumerableList<String> letters() {
        return strings("a", "b", "c", "d", "e", "f");
    }

    private static void assertStepError(Runnable call, int step) {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class, call::run);

        assertEquals(DiwanCollectionsErrorCode.STEP_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("step", step), error.context());
        assertEquals(
                "diwan.collections.STEP_TOO_SMALL: nth step must be at least 1: " + step,
                error.getMessage());
    }

    @Test
    void nthTakesEveryFourthElementFromTheStart() {
        assertEquals(asList("a", "e"), letters().nth(4));
    }

    @Test
    void nthWithOffsetOneStartsAtTheSecondElement() {
        assertEquals(asList("b", "f"), letters().nth(4, 1));
    }

    @Test
    void nthWithOffsetTwoAndStepFourKeepsOnlyTheThird() {
        assertEquals(asList("c"), letters().nth(4, 2));
    }

    @Test
    void nthWithOffsetThreeAndStepFourKeepsOnlyTheFourth() {
        assertEquals(asList("d"), letters().nth(4, 3));
    }

    @Test
    void nthWithStepTwoAndOffsetTwoTakesThirdAndFifth() {
        assertEquals(asList("c", "e"), letters().nth(2, 2));
    }

    @Test
    void nthWithStepOneAndOffsetTwoTakesTheRestFromTheThird() {
        assertEquals(asList("c", "d", "e", "f"), letters().nth(1, 2));
    }

    @Test
    void nthWithNegativeOffsetCountsFromTheEnd() {
        assertEquals(asList("e", "f"), letters().nth(1, -2));
    }

    @Test
    void nthWithStepTwoAndOffsetMinusFourTakesThirdAndFifth() {
        assertEquals(asList("c", "e"), letters().nth(2, -4));
    }

    @Test
    void nthWithStepFourAndOffsetMinusTwoKeepsOnlyTheFifth() {
        assertEquals(asList("e"), letters().nth(4, -2));
    }

    @Test
    void nthWithStepTwoAndOffsetMinusTwoKeepsOnlyTheFifth() {
        assertEquals(asList("e"), letters().nth(2, -2));
    }

    @Test
    void nthWithStepOneReturnsAllElementsAsADifferentInstance() {
        EnumerableList<String> list = letters();

        EnumerableList<String> result = list.nth(1);

        assertEquals(asList("a", "b", "c", "d", "e", "f"), result);
        assertNotSame(list, result);
    }

    @Test
    void nthWithStepTwoTakesEverySecondElement() {
        assertEquals(asList("a", "c", "e"), letters().nth(2));
    }

    @Test
    void nthWithStepLargerThanTheSizeKeepsOnlyTheFirst() {
        assertEquals(asList("a"), letters().nth(10));
    }

    @Test
    void nthWithLargestStepKeepsOnlyTheFirst() {
        assertEquals(asList("a"), letters().nth(Integer.MAX_VALUE));
    }

    @Test
    void nthWithLargestOffsetIsEmpty() {
        assertEquals(asList(), letters().nth(1, Integer.MAX_VALUE));
    }

    @Test
    void nthWithLargestStepAndOffsetOneKeepsTheSecond() {
        assertEquals(asList("b"), letters().nth(Integer.MAX_VALUE, 1));
    }

    @Test
    void nthWithLargestStepAndOffsetMinusTwoKeepsTheFifth() {
        assertEquals(asList("e"), letters().nth(Integer.MAX_VALUE, -2));
    }

    @Test
    void nthWithSmallestOffsetStartsAtTheBeginning() {
        assertEquals(
                asList("a", "b", "c", "d", "e", "f"), letters().nth(1, Integer.MIN_VALUE));
    }

    @Test
    void nthResultIsReadOnly() {
        EnumerableList<String> result = letters().nth(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add("x"));
    }

    @Test
    void nthWithOffsetResultIsReadOnly() {
        EnumerableList<String> result = letters().nth(2, 1);

        assertThrows(UnsupportedOperationException.class, () -> result.add("x"));
    }

    @Test
    void nthResultIsNotTheReceiver() {
        EnumerableList<String> list = letters();

        assertNotSame(list, list.nth(2));
        assertNotSame(list, list.nth(2, 1));
    }

    @Test
    void nthLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = letters();

        list.nth(2);
        list.nth(3, -2);

        assertEquals(asList("a", "b", "c", "d", "e", "f"), list);
    }

    @Test
    void nthKeepsANullElement() {
        EnumerableList<String> list = strings("a", null, "c", null);

        assertEquals(asList(null, null), list.nth(2, 1));
        assertEquals(asList("a", "c"), list.nth(2));
    }

    @Test
    void nthOnAnEmptyReceiverIsEmpty() {
        EnumerableList<String> empty = EnumerableList.empty();

        assertEquals(asList(), empty.nth(3));
        assertEquals(asList(), empty.nth(3, 2));
        assertEquals(asList(), empty.nth(3, -2));
    }

    @Test
    void nthWithZeroStepThrowsStepTooSmall() {
        EnumerableList<String> list = letters();

        assertStepError(() -> list.nth(0), 0);
    }

    @Test
    void nthWithNegativeStepThrowsStepTooSmall() {
        EnumerableList<String> list = letters();

        assertStepError(() -> list.nth(-1), -1);
    }

    @Test
    void nthWithZeroStepAndAnOffsetThrowsStepTooSmall() {
        EnumerableList<String> list = letters();

        assertStepError(() -> list.nth(0, 2), 0);
    }

    @Test
    void nthWithSmallestStepThrowsStepTooSmall() {
        EnumerableList<String> list = letters();

        assertStepError(() -> list.nth(Integer.MIN_VALUE), Integer.MIN_VALUE);
    }

    @Test
    void nthStepErrorLeavesTheReceiverUnchanged() {
        EnumerableList<String> list = letters();

        assertThrows(DiwanCollectionsException.class, () -> list.nth(0));

        assertEquals(asList("a", "b", "c", "d", "e", "f"), list);
    }

    @Test
    void nthStepErrorOnAnEmptyReceiverStillThrows() {
        EnumerableList<String> empty = EnumerableList.empty();

        assertStepError(() -> empty.nth(0), 0);
        assertStepError(() -> empty.nth(-1, 2), -1);
    }

    @Test
    void nthStepErrorNeverReadsTheReceiver() {
        EnumerableList<String> unreadable = new Unreadable<>();

        assertStepError(() -> unreadable.nth(0), 0);
        assertStepError(() -> unreadable.nth(-5, 1), -5);
    }

    @Test
    void nthOffsetNeverThrows() {
        EnumerableList<String> list = letters();

        assertEquals(asList(), list.nth(2, Integer.MAX_VALUE));
        assertEquals(asList("a", "c", "e"), list.nth(2, Integer.MIN_VALUE));
        assertEquals(asList(), EnumerableList.<String>empty().nth(2, Integer.MIN_VALUE));
    }
}
