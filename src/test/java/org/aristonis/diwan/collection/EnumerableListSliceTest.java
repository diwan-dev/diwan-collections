// --- about start ---
// desc: Tests slice(offset) and slice(offset, length).
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import org.junit.jupiter.api.Test;

class EnumerableListSliceTest {

    private static EnumerableList<Integer> ints(Integer... items) {
        return EnumerableList.of(asList(items));
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    @Test
    void sliceWithPositiveOffsetSkipsThatManyElements() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(3);

        assertEquals(asList(4, 5, 6, 7, 8), result);
    }

    @Test
    void sliceWithNegativeOffsetStartsFromTheEnd() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(-3);

        assertEquals(asList(6, 7, 8), result);
    }

    @Test
    void sliceWithOffsetAndLengthTakesThatManyElements() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(3, 3);

        assertEquals(asList(4, 5, 6), result);
    }

    @Test
    void sliceWithNegativeLengthStopsThatManyFromTheEnd() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(3, -1);

        assertEquals(asList(4, 5, 6, 7), result);
    }

    @Test
    void sliceWithNegativeOffsetAndPositiveLengthTakesFromTheEndOffset() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(-5, 3);

        assertEquals(asList(4, 5, 6), result);
    }

    @Test
    void sliceWithNegativeOffsetAndNegativeLengthTakesTheMiddle() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4, 5, 6, 7, 8);

        EnumerableList<Integer> result = list.slice(-6, -2);

        assertEquals(asList(3, 4, 5, 6), result);
    }

    @Test
    void sliceWithZeroLengthReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(1, 0);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithNegativeOffsetBeyondTheStartStartsAtTheFirstElement() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(-5);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void sliceWithNegativeLengthBeyondTheSizeReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(0, -5);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithOffsetAndLengthBothNegativeTwoReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(-2, -2);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithOffsetBeyondTheSizeReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(10);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceFromZeroReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(0);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void sliceFromMinValueReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MIN_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void sliceFromMaxValueReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MAX_VALUE);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithMaxLengthReturnsTheRest() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(0, Integer.MAX_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void sliceWithMaxOffsetAndMaxLengthReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithMinOffsetAndMaxLengthReturnsAllElements() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MIN_VALUE, Integer.MAX_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }

    @Test
    void sliceWithMinLengthReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(1, Integer.MIN_VALUE);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithMinOffsetAndMinLengthReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MIN_VALUE, Integer.MIN_VALUE);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceWithMaxOffsetAndMinLengthReturnsEmpty() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MAX_VALUE, Integer.MIN_VALUE);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceOnEmptyReceiverFromZeroReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.slice(0);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceOnEmptyReceiverWithLengthReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.slice(0, 5);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceOnEmptyReceiverWithNegativeArgumentsReturnsEmpty() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.slice(-3, -1);

        assertEquals(Collections.<Integer>emptyList(), result);
    }

    @Test
    void sliceKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<String> result = list.slice(1);

        assertEquals(asList(null, "b"), result);
    }

    @Test
    void sliceWithLengthKeepsNullElements() {
        EnumerableList<String> list = strings("a", null, "b");

        EnumerableList<String> result = list.slice(0, 2);

        assertEquals(asList("a", null), result);
    }

    @Test
    void sliceFromZeroReturnsAnotherInstance() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(0);

        assertNotSame(list, result);
    }

    @Test
    void sliceResultIsReadOnly() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(1);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void sliceWithLengthResultIsReadOnly() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(1, 1);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void sliceFromZeroResultIsReadOnly() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(0);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void emptySliceResultIsReadOnly() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(10);

        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void sliceLeavesTheReceiverUnchangedAndReturnsAnotherInstance() {
        EnumerableList<Integer> list = ints(1, 2, 3, 4);

        EnumerableList<Integer> result = list.slice(1, 2);

        assertNotSame(list, result);
        assertEquals(asList(1, 2, 3, 4), list);
    }

    @Test
    void sliceOnEmptyReceiverReturnsAnotherReadOnlyInstance() {
        EnumerableList<Integer> list = EnumerableList.empty();

        EnumerableList<Integer> result = list.slice(0);

        assertNotSame(list, result);
        assertThrows(UnsupportedOperationException.class, () -> result.add(9));
    }

    @Test
    void sliceWithExtremeArgumentsThrowsNoException() {
        EnumerableList<Integer> list = ints(1, 2, 3);

        EnumerableList<Integer> result = list.slice(Integer.MIN_VALUE, Integer.MAX_VALUE);

        assertEquals(asList(1, 2, 3), result);
    }
}
