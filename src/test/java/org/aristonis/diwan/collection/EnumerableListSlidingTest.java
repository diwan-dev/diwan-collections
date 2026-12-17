// --- about start ---
// desc: Tests sliding(size) and sliding(size, step).
// outline: EnumerableListSlidingTest
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.list.HookedListFixtures.ints;
import static org.aristonis.diwan.collection.list.HookedListFixtures.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListSlidingTest {

    private static final String SIZE_MESSAGE =
            "diwan.collections.SIZE_TOO_SMALL: sliding size must be at least 1: ";
    private static final String STEP_MESSAGE =
            "diwan.collections.STEP_TOO_SMALL: sliding step must be at least 1: ";

    private static EnumerableList<Integer> range(int from, int to) {
        int[] values = new int[to - from + 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = from + i;
        }
        return ints(values);
    }

    private static <T> List<List<T>> nested(EnumerableList<EnumerableList<T>> windows) {
        List<List<T>> copy = new ArrayList<>();
        for (EnumerableList<T> window : windows) {
            copy.add(new ArrayList<>(window));
        }
        return copy;
    }

    private static void assertSizeError(DiwanCollectionsException error, int size) {
        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("size", size), error.context());
        assertEquals(SIZE_MESSAGE + size, error.getMessage());
    }

    private static void assertStepError(DiwanCollectionsException error, int step) {
        assertEquals(DiwanCollectionsErrorCode.STEP_TOO_SMALL, error.errorCode());
        assertEquals(Map.of("step", step), error.context());
        assertEquals(STEP_MESSAGE + step, error.getMessage());
    }

    // sliding(size)

    @Test
    void slidingOfTwoOverThreeElementsGivesTwoOverlappingWindows() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertEquals(asList(asList(1, 2), asList(2, 3)), nested(result));
    }

    @Test
    void slidingOfTwoOverTwoElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 2);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertEquals(asList(asList(1, 2)), nested(result));
    }

    @Test
    void slidingOfTwoOverOneElementGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 1);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertTrue(result.isEmpty());
    }

    @Test
    void slidingOfThreeOverTwoElementsGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 2);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3);

        assertEquals(new ArrayList<List<Integer>>(), nested(result));
    }

    @Test
    void slidingOfThreeOverThreeElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3);

        assertEquals(asList(asList(1, 2, 3)), nested(result));
    }

    @Test
    void slidingOfThreeOverFourElementsGivesTwoWindows() {
        EnumerableList<Integer> list = range(1, 4);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3);

        assertEquals(asList(asList(1, 2, 3), asList(2, 3, 4)), nested(result));
    }

    @Test
    void slidingOfOneGivesSingleElementWindows() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(1);

        assertEquals(asList(asList(1), asList(2), asList(3)), nested(result));
    }

    @Test
    void slidingWithSizeEqualToTheCountGivesOneWindowOfEverything() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(5);

        assertEquals(asList(asList(1, 2, 3, 4, 5)), nested(result));
    }

    @Test
    void slidingWithSizeAboveTheCountGivesNoWindowWithoutOverflow() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(Integer.MAX_VALUE);

        assertTrue(result.isEmpty());
    }

    @Test
    void windowsOfSlidingOfTwoOverlapButAreDifferentLists() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertNotSame(result.get(0), result.get(1));
        assertEquals(result.get(0).get(1), result.get(1).get(0));
    }

    // sliding(size, step)

    @Test
    void slidingOfTwoWithStepThreeOverFiveElementsSkipsBetweenWindows() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertEquals(asList(asList(1, 2), asList(4, 5)), nested(result));
    }

    @Test
    void slidingOfTwoWithStepThreeOverFourElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 4);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertEquals(asList(asList(1, 2)), nested(result));
    }

    @Test
    void slidingOfTwoWithStepThreeOverThreeElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertEquals(asList(asList(1, 2)), nested(result));
    }

    @Test
    void slidingOfTwoWithStepThreeOverTwoElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 2);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertEquals(asList(asList(1, 2)), nested(result));
    }

    @Test
    void slidingOfTwoWithStepThreeOverOneElementGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 1);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertTrue(result.isEmpty());
    }

    @Test
    void slidingOfThreeWithStepTwoGivesWindowsThatShareOneElement() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3, 2);

        assertEquals(asList(asList(1, 2, 3), asList(3, 4, 5)), nested(result));
    }

    @Test
    void slidingOfThreeWithStepTwoOverSixElementsDropsTheIncompleteTail() {
        EnumerableList<Integer> list = range(1, 6);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3, 2);

        assertEquals(asList(asList(1, 2, 3), asList(3, 4, 5)), nested(result));
    }

    @Test
    void slidingOfThreeWithStepTwoOverFourElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 4);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3, 2);

        assertEquals(asList(asList(1, 2, 3)), nested(result));
    }

    @Test
    void slidingOfThreeWithStepTwoOverTwoElementsGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 2);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(3, 2);

        assertTrue(result.isEmpty());
    }

    @Test
    void slidingWindowCountFollowsTheFormulaAcrossSizesAndSteps() {
        for (int count = 0; count <= 8; count++) {
            for (int size = 1; size <= 4; size++) {
                for (int step = 1; step <= 4; step++) {
                    EnumerableList<Integer> list = count == 0 ? ints() : range(1, count);

                    int windows = list.sliding(size, step).size();

                    int expected = count < size ? 0 : (count - size) / step + 1;
                    assertEquals(expected, windows,
                            "count " + count + " size " + size + " step " + step);
                }
            }
        }
    }

    @Test
    void slidingOfOneWithMaxStepOverFiveElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(1, Integer.MAX_VALUE);

        assertEquals(asList(asList(1)), nested(result));
    }

    @Test
    void slidingOfTwoWithMaxStepOverFiveElementsGivesOneWindow() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, Integer.MAX_VALUE);

        assertEquals(asList(asList(1, 2)), nested(result));
    }

    @Test
    void slidingWithMaxSizeGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 5);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(Integer.MAX_VALUE);

        assertEquals(new ArrayList<List<Integer>>(), nested(result));
    }

    @Test
    void slidingWithMaxSizeAndMaxStepOverThreeElementsGivesNoWindow() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result =
                list.sliding(Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertTrue(result.isEmpty());
    }

    // result shape

    @Test
    void slidingResultIsReadOnly() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertThrows(UnsupportedOperationException.class, () -> result.add(ints(9)));
    }

    @Test
    void slidingWindowsAreReadOnly() {
        EnumerableList<Integer> list = range(1, 3);

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2);

        assertThrows(UnsupportedOperationException.class, () -> result.get(0).add(9));
    }

    @Test
    void slidingResultIsNotTheReceiver() {
        EnumerableList<Integer> list = range(1, 3);

        Object result = list.sliding(1);

        assertNotSame(list, result);
    }

    @Test
    void slidingLeavesTheReceiverUnchanged() {
        EnumerableList<Integer> list = range(1, 5);

        list.sliding(2, 3);

        assertEquals(asList(1, 2, 3, 4, 5), list);
    }

    @Test
    void slidingKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<EnumerableList<String>> result = list.sliding(2);

        assertEquals(asList(asList("a", null), asList(null, "b")), nested(result));
    }

    @Test
    void slidingOfAnEmptyListGivesAnEmptyResult() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<EnumerableList<Integer>> result = list.sliding(2, 3);

        assertTrue(result.isEmpty());
    }

    // errors

    @Test
    void slidingWithSizeZeroThrowsSizeTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(0));

        assertSizeError(error, 0);
    }

    @Test
    void slidingWithNegativeSizeThrowsSizeTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(-1));

        assertSizeError(error, -1);
    }

    @Test
    void slidingWithSizeZeroAndAStepThrowsSizeTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(0, 1));

        assertSizeError(error, 0);
    }

    @Test
    void slidingWithNegativeSizeAndAStepThrowsSizeTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(-1, 1));

        assertSizeError(error, -1);
    }

    @Test
    void slidingWithStepZeroThrowsStepTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(2, 0));

        assertStepError(error, 0);
    }

    @Test
    void slidingWithNegativeStepThrowsStepTooSmall() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(2, -1));

        assertStepError(error, -1);
    }

    @Test
    void slidingWithSizeAndStepBothZeroReportsTheSizeFirst() {
        EnumerableList<Integer> list = range(1, 5);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(0, 0));

        assertSizeError(error, 0);
    }

    @Test
    void slidingWithAnInvalidSizeThrowsOnAnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(0));

        assertSizeError(error, 0);
    }

    @Test
    void slidingWithAnInvalidStepThrowsOnAnEmptyList() {
        EnumerableList<Integer> list = EnumerableList.empty();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(2, 0));

        assertStepError(error, 0);
    }

    @Test
    void slidingWithAnInvalidSizeThrowsBeforeReadingTheList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(-1));

        assertSizeError(error, -1);
    }

    @Test
    void slidingWithAnInvalidStepThrowsBeforeReadingTheList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(2, -1));

        assertStepError(error, -1);
    }

    @Test
    void slidingWithSizeAndStepBothInvalidReportsTheSizeBeforeReadingTheList() {
        EnumerableList<Integer> list = new HookedListFixtures.Unreadable<>();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> list.sliding(0, 0));

        assertSizeError(error, 0);
    }
}
