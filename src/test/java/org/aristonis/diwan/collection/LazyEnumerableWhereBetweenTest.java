// --- about start ---
// desc: Tests that whereBetween and whereNotBetween on a lazy view match the list results, check
//   their arguments at the call and read and close the source like filter and reject.
// outline: list parity, ranges, null keys, compareTo failures, null arguments, take, laziness,
//   closing
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import org.aristonis.diwan.collection.CompareKeys.Counted;
import org.aristonis.diwan.collection.CompareKeys.Failing;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableWhereBetweenTest {

    private record Row<K>(K v) {}

    private static <K> List<Row<K>> rowsOf(List<K> values) {
        List<Row<K>> rows = new ArrayList<>();
        for (K value : values) {
            rows.add(new Row<>(value));
        }
        return rows;
    }

    private static List<Row<Integer>> ints(Integer... values) {
        return rowsOf(asList(values));
    }

    private static <K> List<K> keys(List<Row<K>> rows) {
        List<K> keys = new ArrayList<>();
        for (Row<K> row : rows) {
            keys.add(row.v());
        }
        return keys;
    }

    private static List<Integer> numbers(int count) {
        List<Integer> numbers = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            numbers.add(i);
        }
        return numbers;
    }

    private static Integer self(Integer number) {
        return number;
    }

    private static <K> void assertSameItems(List<Row<K>> expected, List<Row<K>> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    /** Views an object column as integers without checking, so compareTo meets the wrong type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Function<Row<Object>, Integer> uncheckedIntegerKey() {
        Function<Row<Object>, Object> plain = Row::v;
        return (Function) plain;
    }

    @Test
    void whereBetweenAndWhereNotBetweenGiveTheListResultOnEveryRow() {
        List<List<Row<Integer>>> sources = asList(ints(1, 2, 3, 3, 4), ints(1, 2, 3, 4, 5),
                ints(null, 2, null, 4), ints(null, null), ints());
        List<int[]> ranges = asList(new int[] {2, 4}, new int[] {-1, 1}, new int[] {3, 3},
                new int[] {4, 2}, new int[] {2, 3});

        for (List<Row<Integer>> source : sources) {
            for (int[] range : ranges) {
                EnumerableList<Row<Integer>> list = EnumerableList.of(source);

                assertSameItems(list.whereBetween(Row::v, range[0], range[1]),
                        LazyEnumerable.from(source).whereBetween(Row::v, range[0], range[1])
                                .toList());
                assertSameItems(list.whereNotBetween(Row::v, range[0], range[1]),
                        LazyEnumerable.from(source).whereNotBetween(Row::v, range[0], range[1])
                                .toList());
            }
        }
        assertParity(rowsOf(asList(-0.0, 0.0, 0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY)),
                0.0, 1.0);
        assertParity(rowsOf(asList(-0.0, 0.0, 0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY)),
                0.0, Double.NaN);
        assertParity(rowsOf(asList(new BigDecimal("1.0"), new BigDecimal("1.00"),
                new BigDecimal("2"))), new BigDecimal("1.00"), new BigDecimal("1.00"));
    }

    private static <K extends Comparable<? super K>> void assertParity(List<Row<K>> source,
            K from, K to) {
        EnumerableList<Row<K>> list = EnumerableList.of(source);

        assertSameItems(list.whereBetween(Row::v, from, to),
                LazyEnumerable.from(source).whereBetween(Row::v, from, to).toList());
        assertSameItems(list.whereNotBetween(Row::v, from, to),
                LazyEnumerable.from(source).whereNotBetween(Row::v, from, to).toList());
    }

    @Test
    void theRangeIncludesBothBounds() {
        List<Row<Integer>> source = ints(1, 2, 3, 4, 5);

        assertEquals(asList(2, 3, 4), keys(LazyEnumerable.from(source)
                .whereBetween(Row::v, 2, 4).toList()));
        assertEquals(asList(1, 5), keys(LazyEnumerable.from(source)
                .whereNotBetween(Row::v, 2, 4).toList()));
    }

    @Test
    void reversedBoundsMatchNothingAndWhereNotBetweenKeepsEverything() {
        Row<Integer> one = new Row<>(1);
        Row<Integer> nullRow = new Row<>(null);
        List<Row<Integer>> source = asList(one, nullRow);

        assertTrue(LazyEnumerable.from(source).whereBetween(Row::v, 4, 2).toList().isEmpty());
        assertSameItems(source,
                LazyEnumerable.from(source).whereNotBetween(Row::v, 4, 2).toList());
    }

    @Test
    void aNullKeyIsSkippedByWhereBetweenAndKeptByWhereNotBetween() {
        List<Row<Integer>> source = ints(null, 2, null, 9);

        assertEquals(asList(2), keys(LazyEnumerable.from(source)
                .whereBetween(Row::v, 2, 3).toList()));
        assertEquals(asList(null, null, 9), keys(LazyEnumerable.from(source)
                .whereNotBetween(Row::v, 2, 3).toList()));
        assertTrue(LazyEnumerable.from(ints(null, null)).whereBetween(Row::v, 1, 2)
                .toList().isEmpty());
        assertEquals(asList(null, null), keys(LazyEnumerable.from(ints(null, null))
                .whereNotBetween(Row::v, 1, 2).toList()));
    }

    @Test
    void everyMethodHasANonMatchingRow() {
        List<Row<Integer>> source = ints(1, 2);

        assertTrue(LazyEnumerable.from(source).whereBetween(Row::v, 8, 9).toList().isEmpty());
        assertEquals(asList(1, 2), keys(LazyEnumerable.from(source)
                .whereNotBetween(Row::v, 8, 9).toList()));
    }

    @Test
    void resultItemsAreTheSameInstancesInSourceOrder() {
        Row<Integer> first = new Row<>(3);
        Row<Integer> second = new Row<>(9);
        Row<Integer> third = new Row<>(3);

        List<Row<Integer>> result = LazyEnumerable.from(asList(first, second, third))
                .whereBetween(Row::v, 3, 3).toList();

        assertSameItems(asList(first, third), result);
    }

    @Test
    void textKeysCompareByStringCompareTo() {
        List<Row<String>> digits = rowsOf(asList("10", "9", "2", "5", "05"));
        List<Row<String>> letters = rowsOf(asList("B", "a", "b", "A"));

        assertEquals(asList("10", "2", "5"), keys(LazyEnumerable.from(digits)
                .whereBetween(Row::v, "1", "5").toList()));
        assertEquals(asList("B", "a", "A"), keys(LazyEnumerable.from(letters)
                .whereBetween(Row::v, "A", "a").toList()));
        assertEquals(asList("b"), keys(LazyEnumerable.from(letters)
                .whereNotBetween(Row::v, "A", "a").toList()));
    }

    @Test
    void doubleKeysFollowDoubleCompareTo() {
        List<Row<Double>> column = rowsOf(asList(-0.0, 0.0, 0.5, 1.0, Double.NaN,
                Double.POSITIVE_INFINITY));

        assertEquals(asList(0.0, 0.5, 1.0), keys(LazyEnumerable.from(column)
                .whereBetween(Row::v, 0.0, 1.0).toList()));
        assertEquals(asList(-0.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(LazyEnumerable.from(column).whereNotBetween(Row::v, 0.0, 1.0).toList()));
        assertEquals(asList(0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(LazyEnumerable.from(column).whereNotBetween(Row::v, -0.0, 0.0).toList()));
        assertEquals(asList(-0.0, 0.0), keys(LazyEnumerable.from(column)
                .whereBetween(Row::v, -0.0, 0.0).toList()));
        assertEquals(asList(0.0, 0.5, 1.0, Double.NaN, Double.POSITIVE_INFINITY),
                keys(LazyEnumerable.from(column).whereBetween(Row::v, 0.0, Double.NaN)
                        .toList()));
        assertEquals(asList(-0.0), keys(LazyEnumerable.from(column)
                .whereNotBetween(Row::v, 0.0, Double.NaN).toList()));
        assertEquals(asList(-0.0, Double.NaN), keys(LazyEnumerable.from(column)
                .whereNotBetween(Row::v, 0.0, Double.POSITIVE_INFINITY).toList()));
    }

    @Test
    void decimalKeysCompareByValueNotByScale() {
        BigDecimal oneDot0 = new BigDecimal("1.0");
        BigDecimal oneDot00 = new BigDecimal("1.00");
        BigDecimal two = new BigDecimal("2");
        List<Row<BigDecimal>> column = rowsOf(asList(oneDot0, oneDot00, two));

        assertSameItems(asList(column.get(0), column.get(1)), LazyEnumerable.from(column)
                .whereBetween(Row::v, new BigDecimal("1.00"), new BigDecimal("1.00")).toList());
        assertSameItems(asList(column.get(2)), LazyEnumerable.from(column)
                .whereNotBetween(Row::v, new BigDecimal("1.00"), new BigDecimal("1.00"))
                .toList());
    }

    @Test
    void onlyTheKeyIsComparedAndTheUpperBoundIsSkippedBelowTheLowerBound() {
        Counted from = new Counted(5);
        Counted to = new Counted(8);
        Counted below = new Counted(3);
        Counted inside = new Counted(6);

        List<Row<Counted>> result = LazyEnumerable.from(rowsOf(asList(below, inside)))
                .whereBetween(Row::v, from, to).toList();

        assertEquals(asList(inside), keys(result));
        assertEquals(1, below.compareCalls());
        assertEquals(2, inside.compareCalls());
        assertEquals(0, from.compareCalls());
        assertEquals(0, to.compareCalls());
    }

    @Test
    void aKeyCompareToThatThrowsIsRethrownAsTheSameInstanceAndTheSourceClosesOnce() {
        IllegalStateException failure = new IllegalStateException("boom");
        Failing from = new Failing(new IllegalStateException("bound"));
        Failing to = new Failing(new IllegalStateException("bound"));
        CloseCountingSource<Row<Failing>> between =
                new CloseCountingSource<>(rowsOf(asList(new Failing(failure))));
        CloseCountingSource<Row<Failing>> notBetween =
                new CloseCountingSource<>(rowsOf(asList(new Failing(failure))));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(between).whereBetween(Row::v, from, to).toList());
        IllegalStateException thrownNot = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(notBetween).whereNotBetween(Row::v, from, to)
                        .toList());

        assertSame(failure, thrown);
        assertSame(failure, thrownNot);
        assertEquals(1, between.closeCount());
        assertEquals(1, notBetween.closeCount());
    }

    @Test
    void aMixedColumnThrowsClassCastExceptionAndTheSourceClosesOnce() {
        CloseCountingSource<Row<Object>> between =
                new CloseCountingSource<>(rowsOf(asList((Object) 1, "x", 3)));
        CloseCountingSource<Row<Object>> notBetween =
                new CloseCountingSource<>(rowsOf(asList((Object) 1, "x", 3)));
        CloseCountingSource<Row<Object>> longs =
                new CloseCountingSource<>(rowsOf(asList((Object) 1, 2L)));

        assertThrows(ClassCastException.class, () -> LazyEnumerable.from(between)
                .whereBetween(uncheckedIntegerKey(), 1, 3).toList());
        assertThrows(ClassCastException.class, () -> LazyEnumerable.from(notBetween)
                .whereNotBetween(uncheckedIntegerKey(), 1, 3).toList());
        assertThrows(ClassCastException.class, () -> LazyEnumerable.from(longs)
                .whereBetween(uncheckedIntegerKey(), 1, 3).toList());

        assertEquals(1, between.closeCount());
        assertEquals(1, notBetween.closeCount());
        assertEquals(1, longs.closeCount());
    }

    @Test
    void aNullKeyBoundsOrOneBoundThrowNamedNullPointerExceptionBeforeTheSourceIsOpened() {
        Function<Integer, Integer> nullKey = null;
        Integer nullBound = null;
        PullCountingIterable<Integer> pulls = new PullCountingIterable<>(numbers(3));
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(numbers(3));
        LazyEnumerable<Integer> viaPulls = LazyEnumerable.from(pulls);
        LazyEnumerable<Integer> viaClosing = LazyEnumerable.from(closing);

        assertEquals("key", assertThrows(NullPointerException.class,
                () -> viaPulls.whereBetween(nullKey, nullBound, 2)).getMessage());
        assertEquals("key", assertThrows(NullPointerException.class,
                () -> viaClosing.whereNotBetween(nullKey, 1, 2)).getMessage());
        assertEquals("from", assertThrows(NullPointerException.class,
                () -> viaPulls.whereBetween(LazyEnumerableWhereBetweenTest::self, nullBound,
                        nullBound)).getMessage());
        assertEquals("from", assertThrows(NullPointerException.class,
                () -> viaClosing.whereNotBetween(LazyEnumerableWhereBetweenTest::self, nullBound,
                        2)).getMessage());
        assertEquals("to", assertThrows(NullPointerException.class,
                () -> viaPulls.whereBetween(LazyEnumerableWhereBetweenTest::self, 1,
                        nullBound)).getMessage());
        assertEquals("to", assertThrows(NullPointerException.class,
                () -> viaClosing.whereNotBetween(LazyEnumerableWhereBetweenTest::self, 1,
                        nullBound)).getMessage());
        assertEquals(0, pulls.iteratorCalls());
        assertEquals(0, pulls.nextCalls());
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }

    @Test
    void bothFormsReadNothingUntilTheFirstElementIsAskedFor() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        LazyEnumerable.from(source).whereBetween(LazyEnumerableWhereBetweenTest::self, 3, 9);
        LazyEnumerable.from(source).whereNotBetween(LazyEnumerableWhereBetweenTest::self, 1, 3);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void whereBetweenWithTakeTwoPullsExactlyFourElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereBetween(LazyEnumerableWhereBetweenTest::self, 3, 9).take(2).toList();

        assertEquals(asList(3, 4), result);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereNotBetweenWithTakeTwoPullsExactlyFiveElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereNotBetween(LazyEnumerableWhereBetweenTest::self, 1, 3).take(2).toList();

        assertEquals(asList(4, 5), result);
        assertEquals(5, source.nextCalls());
    }

    @Test
    void whereBetweenCallsHasNextTwiceButPullsOnceAndAllowsNextWithoutHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .whereBetween(LazyEnumerableWhereBetweenTest::self, 3, 9).iterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertEquals(3, source.nextCalls());
        assertEquals(3, iterator.next());
        assertEquals(4, iterator.next());
        assertEquals(4, source.nextCalls());
    }

    @Test
    void bothFormsOnAnEmptySourcePullNothingBeyondTheFirstCheck() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(0));

        assertFalse(LazyEnumerable.from(source)
                .whereBetween(LazyEnumerableWhereBetweenTest::self, 1, 3).iterator().hasNext());
        assertFalse(LazyEnumerable.from(source)
                .whereNotBetween(LazyEnumerableWhereBetweenTest::self, 1, 3).iterator()
                .hasNext());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void theKeyFunctionRunsOncePerItemPerPass() {
        int[] calls = {0};
        LazyEnumerable<Row<Integer>> view = LazyEnumerable.from(ints(1, 2, 3))
                .whereBetween(row -> {
                    calls[0]++;
                    return row.v();
                }, 1, 2);

        view.toList();
        assertEquals(3, calls[0]);
        view.toList();
        assertEquals(6, calls[0]);
    }

    @Test
    void twoPassesReadTheSourceTwiceAndCloseItOnceEach() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(6));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source)
                .whereBetween(LazyEnumerableWhereBetweenTest::self, 2, 4);

        assertEquals(asList(2, 3, 4), view.toList());
        assertEquals(1, source.closeCount());
        assertEquals(asList(2, 3, 4), view.toList());
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
    }

    @Test
    void bothFormsCloseTheSourceOnceOnEarlyStop() {
        CloseCountingSource<Integer> taken = new CloseCountingSource<>(numbers(6));
        CloseCountingSource<Integer> found = new CloseCountingSource<>(numbers(6));

        assertEquals(asList(2, 3), LazyEnumerable.from(taken)
                .whereBetween(LazyEnumerableWhereBetweenTest::self, 2, 5).take(2).toList());
        assertEquals(4, LazyEnumerable.from(found)
                .whereNotBetween(LazyEnumerableWhereBetweenTest::self, 1, 3).findFirst()
                .orElseThrow());

        assertEquals(1, taken.closeCount());
        assertEquals(1, found.closeCount());
    }

    @Test
    void aThrowingKeyFunctionIsRethrownAsTheSameInstanceAndTheSourceClosesOnce() {
        RuntimeException failure = new IllegalStateException("boom");
        AssertionError error = new AssertionError("fatal");
        CloseCountingSource<Integer> failing = new CloseCountingSource<>(numbers(5));
        CloseCountingSource<Integer> erroring = new CloseCountingSource<>(numbers(5));

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> LazyEnumerable.from(failing).whereBetween(number -> {
                    if (number == 3) {
                        throw failure;
                    }
                    return number;
                }, 1, 5).toList());
        AssertionError thrownError = assertThrows(AssertionError.class,
                () -> LazyEnumerable.from(erroring).whereNotBetween(number -> {
                    if (number == 3) {
                        throw error;
                    }
                    return number;
                }, 1, 5).toList());

        assertSame(failure, thrown);
        assertSame(error, thrownError);
        assertEquals(1, failing.closeCount());
        assertEquals(1, erroring.closeCount());
    }
}
