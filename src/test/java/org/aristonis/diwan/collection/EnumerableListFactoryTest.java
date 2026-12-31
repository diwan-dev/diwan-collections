// --- about start ---
// desc: Tests the factories: of, empty, make, times and range.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.RandomAccess;
import org.junit.jupiter.api.Test;

class EnumerableListFactoryTest {

    private static void assertReadOnly(EnumerableList<?> source) {
        @SuppressWarnings("unchecked")
        EnumerableList<Object> list = (EnumerableList<Object>) source;
        List<Runnable> mutators = Arrays.asList(
                () -> list.add("x"),
                () -> list.add(0, "x"),
                () -> list.addAll(Arrays.asList("x")),
                () -> list.addAll(0, Arrays.asList("x")),
                () -> list.remove(0),
                () -> list.remove((Object) "a"),
                () -> list.remove((Object) "absent"),
                () -> list.removeAll(Arrays.asList("a")),
                () -> list.retainAll(Arrays.asList("a")),
                () -> list.removeIf(e -> true),
                () -> list.removeIf(e -> false),
                () -> list.replaceAll(e -> e),
                () -> list.sort(null),
                () -> list.set(0, "x"),
                list::clear);
        for (Runnable mutator : mutators) {
            assertThrows(UnsupportedOperationException.class, mutator::run);
        }
    }

    @Test
    void emptyHasSizeZero() {
        EnumerableList<String> list = EnumerableList.empty();

        assertEquals(0, list.size());
    }

    @Test
    void emptyReportsIsEmpty() {
        EnumerableList<String> list = EnumerableList.empty();

        assertTrue(list.isEmpty());
    }

    @Test
    void emptyEqualsAnEmptyList() {
        EnumerableList<String> list = EnumerableList.empty();

        assertEquals(new ArrayList<String>(), list);
    }

    @Test
    void emptyIsReadOnly() {
        EnumerableList<String> list = EnumerableList.empty();

        assertReadOnly(list);
    }

    @Test
    void makeKeepsOrderAndNull() {
        EnumerableList<String> list = EnumerableList.make("a", null, "c");

        assertEquals(Arrays.asList("a", null, "c"), list);
        assertNull(list.get(1));
    }

    @Test
    void makeWithNoArgumentsIsEmpty() {
        EnumerableList<String> list = EnumerableList.make();

        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
    }

    @Test
    void makeCopiesTheArray() {
        String[] source = {"a", "b", "c"};

        EnumerableList<String> list = EnumerableList.make(source);
        source[0] = "changed";

        assertEquals(Arrays.asList("a", "b", "c"), list);
    }

    @Test
    void makeThrowsNullPointerExceptionForANullObjectArray() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> EnumerableList.make((Object[]) null));
        assertEquals("items", e.getMessage());
    }

    @Test
    void makeThrowsNullPointerExceptionForANullStringArray() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> EnumerableList.make((String[]) null));
        assertEquals("items", e.getMessage());
    }

    @Test
    void makeIsReadOnly() {
        EnumerableList<String> list = EnumerableList.make("a", "b");

        assertReadOnly(list);
    }

    @Test
    void timesBuildsTheFactoryResultsInOrder() {
        EnumerableList<Integer> list = EnumerableList.times(3, i -> i * 10);

        assertEquals(Arrays.asList(10, 20, 30), list);
    }

    @Test
    void timesWithZeroCountIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.times(0, i -> i);

        assertTrue(list.isEmpty());
    }

    @Test
    void timesWithNegativeCountIsEmpty() {
        EnumerableList<Integer> list = EnumerableList.times(-4, i -> i);

        assertTrue(list.isEmpty());
    }

    @Test
    void timesWithCountOneHasOneItem() {
        EnumerableList<Integer> list = EnumerableList.times(1, i -> i * 10);

        assertEquals(Arrays.asList(10), list);
    }

    @Test
    void timesPassesOneThroughCountToTheFactoryInOrder() {
        List<Integer> seen = new ArrayList<>();

        EnumerableList.times(4, i -> {
            seen.add(i);
            return i;
        });

        assertEquals(Arrays.asList(1, 2, 3, 4), seen);
    }

    @Test
    void timesDoesNotCallTheFactoryWhenCountIsBelowOne() {
        List<Integer> seen = new ArrayList<>();

        EnumerableList.times(0, i -> {
            seen.add(i);
            return i;
        });

        assertTrue(seen.isEmpty());
    }

    @Test
    void timesThrowsNullPointerExceptionForANullFactoryWithZeroCount() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> EnumerableList.times(0, null));
        assertEquals("factory", e.getMessage());
    }

    @Test
    void timesThrowsNullPointerExceptionForANullFactoryWithPositiveCount() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> EnumerableList.times(3, null));
        assertEquals("factory", e.getMessage());
    }

    @Test
    void timesIsReadOnly() {
        EnumerableList<Integer> list = EnumerableList.times(2, i -> i);

        assertReadOnly(list);
    }

    @Test
    void rangeCountsUpInclusive() {
        EnumerableList<Integer> list = EnumerableList.range(1, 3);

        assertEquals(Arrays.asList(1, 2, 3), list);
    }

    @Test
    void rangeCountsDownWhenFromIsGreaterThanTo() {
        EnumerableList<Integer> list = EnumerableList.range(5, 1);

        assertEquals(Arrays.asList(5, 4, 3, 2, 1), list);
    }

    @Test
    void rangeCountsDownAcrossZero() {
        EnumerableList<Integer> list = EnumerableList.range(2, -2);

        assertEquals(Arrays.asList(2, 1, 0, -1, -2), list);
    }

    @Test
    void rangeWithEqualBoundsHasOneValue() {
        EnumerableList<Integer> list = EnumerableList.range(3, 3);

        assertEquals(Arrays.asList(3), list);
    }

    @Test
    void rangeAtTheTopBoundaryThatFitsHasThreeValues() {
        EnumerableList<Integer> list = EnumerableList.range(Integer.MAX_VALUE - 2, Integer.MAX_VALUE);

        assertEquals(Arrays.asList(Integer.MAX_VALUE - 2, Integer.MAX_VALUE - 1, Integer.MAX_VALUE), list);
    }

    @Test
    void rangeThrowsRangeTooLargeWhenTheFullIntegerSpanCountsUp() {
        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE));

        assertEquals(
                "diwan.collections.RANGE_TOO_LARGE: Range from -2147483648 to 2147483647 "
                        + "has more than 2147483647 values.",
                thrown.getMessage());
        assertEquals(DiwanCollectionsErrorCode.RANGE_TOO_LARGE, thrown.errorCode());
        assertEquals(Map.of("from", Integer.MIN_VALUE, "to", Integer.MAX_VALUE), thrown.context());
    }

    @Test
    void rangeThrowsRangeTooLargeWhenTheFullIntegerSpanCountsDown() {
        DiwanCollectionsException thrown = assertThrows(
                DiwanCollectionsException.class,
                () -> EnumerableList.range(Integer.MAX_VALUE, Integer.MIN_VALUE));

        assertEquals(
                "diwan.collections.RANGE_TOO_LARGE: Range from 2147483647 to -2147483648 "
                        + "has more than 2147483647 values.",
                thrown.getMessage());
        assertEquals(DiwanCollectionsErrorCode.RANGE_TOO_LARGE, thrown.errorCode());
        assertEquals(Map.of("from", Integer.MAX_VALUE, "to", Integer.MIN_VALUE), thrown.context());
    }

    @Test
    void rangeIsReadOnly() {
        EnumerableList<Integer> list = EnumerableList.range(1, 3);

        assertReadOnly(list);
    }

    @Test
    void rangeResultIsNotEmpty() {
        EnumerableList<Integer> list = EnumerableList.range(3, 3);

        assertFalse(list.isEmpty());
    }

    @Test
    void ofCopiesASourceThatIsChangedLater() {
        List<String> source = new ArrayList<>(Arrays.asList("a", "b"));
        EnumerableList<String> list = EnumerableList.of(source);

        source.add("d");

        assertEquals(Arrays.asList("a", "b"), list);
    }

    @Test
    void ofReturnsAnEarlierResultUnchanged() {
        EnumerableList<String> result = EnumerableList.of(Arrays.asList("a", "b"));

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void ofReturnsAMakeResultUnchanged() {
        EnumerableList<Integer> result = EnumerableList.make(1, 2);

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void ofReturnsATimesResultUnchanged() {
        EnumerableList<Integer> result = EnumerableList.times(2, i -> i);

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void ofReturnsARangeResultUnchanged() {
        EnumerableList<Integer> result = EnumerableList.range(1, 2);

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void ofReturnsAnEmptyResultUnchanged() {
        EnumerableList<String> result = EnumerableList.empty();

        assertSame(result, EnumerableList.of(result));
    }

    @Test
    void ofResultIsRandomAccess() {
        EnumerableList<String> list = EnumerableList.of(new ArrayList<>(Arrays.asList("a", "b")));

        assertTrue(list instanceof RandomAccess);
    }
}
