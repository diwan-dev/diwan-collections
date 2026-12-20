// --- about start ---
// desc: Tests that whereIn and whereNotIn on a lazy view match the list results, copy the
//   values at the call and read the source lazily.
// outline: list parity, copy at the call, null arguments, take, laziness, closing
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.AbstractCollection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableWhereInTest {

    private record Row(Object v) {}

    /** A values collection that counts its iterator calls. */
    private static final class CountingValues extends AbstractCollection<Object> {

        private final List<Object> items;
        private int iteratorCalls;

        CountingValues(Object... items) {
            this.items = new ArrayList<>(asList(items));
        }

        @Override
        public Iterator<Object> iterator() {
            iteratorCalls++;
            return items.iterator();
        }

        @Override
        public int size() {
            return items.size();
        }

        int iteratorCalls() {
            return iteratorCalls;
        }
    }

    private static List<Row> rows(Object... values) {
        List<Row> rows = new ArrayList<>();
        for (Object value : values) {
            rows.add(new Row(value));
        }
        return rows;
    }

    private static List<Integer> numbers(int count) {
        List<Integer> numbers = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            numbers.add(i);
        }
        return numbers;
    }

    private static List<Object> keys(List<Row> rows) {
        List<Object> keys = new ArrayList<>();
        for (Row row : rows) {
            keys.add(row.v());
        }
        return keys;
    }

    private static final List<Integer> EVENS = asList(2, 4, 6, 8, 10);
    private static final List<Integer> ODDS = asList(1, 3, 5, 7, 9);

    private static Integer self(Integer number) {
        return number;
    }

    private static void assertSameItems(List<?> expected, List<?> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }


    @Test
    void whereInAndWhereNotInGiveTheListResultOnEveryRow() {
        List<Row> chained = rows(1, 2, 3, 3, 4);
        List<Row> mixed = rows(1, 2, 3, "3", 4);
        List<Row> nulls = rows(1, null, 2, 0, "");
        List<Row> doubles = rows(-0.0, 0.0, Double.NaN);
        List<Row> decimals = rows(new BigDecimal("1.0"), new BigDecimal("1.00"));
        List<List<Row>> sources = asList(chained, mixed, nulls, doubles, decimals, rows());
        List<List<?>> valueSets = asList(asList(1, 3), asList("3"), asList(1, null), asList(),
                asList(0.0), asList(Double.NaN), asList(new BigDecimal("1.00")));

        for (List<Row> source : sources) {
            for (List<?> values : valueSets) {
                EnumerableList<Row> list = EnumerableList.of(source);

                assertSameItems(list.whereIn(Row::v, values),
                        LazyEnumerable.from(source).whereIn(Row::v, values).toList());
                assertSameItems(list.whereNotIn(Row::v, values),
                        LazyEnumerable.from(source).whereNotIn(Row::v, values).toList());
            }
        }
    }

    @Test
    void chainedCallsGiveTheSameTypeRows() {
        List<Row> source = rows(1, 2, 3, 3, 4);

        assertEquals(asList(1, 3, 3), keys(LazyEnumerable.from(source)
                .whereIn(Row::v, asList(1, 3)).toList()));
        assertEquals(asList(), keys(LazyEnumerable.from(source)
                .whereIn(Row::v, asList(2)).whereIn(Row::v, asList(1, 3)).toList()));
        assertEquals(asList(1), keys(LazyEnumerable.from(source)
                .whereIn(Row::v, asList(1)).whereIn(Row::v, asList(1, 3)).toList()));
        assertEquals(asList(2, 4), keys(LazyEnumerable.from(source)
                .whereNotIn(Row::v, asList(1, 3)).toList()));
        assertEquals(asList(4), keys(LazyEnumerable.from(source)
                .whereNotIn(Row::v, asList(2)).whereNotIn(Row::v, asList(1, 3)).toList()));
    }

    @Test
    void everyMethodHasANonMatchingRowAndANullKeyRow() {
        List<Row> source = rows(1, 2);
        List<Row> nulls = rows(null, null);

        assertTrue(LazyEnumerable.from(source).whereIn(Row::v, asList(9)).toList().isEmpty());
        assertEquals(asList(1, 2), keys(LazyEnumerable.from(source)
                .whereNotIn(Row::v, asList(9)).toList()));
        assertTrue(LazyEnumerable.from(nulls).whereIn(Row::v, asList(1)).toList().isEmpty());
        assertEquals(asList(null, null), keys(LazyEnumerable.from(nulls)
                .whereNotIn(Row::v, asList(1)).toList()));
    }

    @Test
    void anImmutableCallerValuesCollectionWorksWithANullKeyRow() {
        List<Row> source = rows(1, null, 2, 3);

        assertEquals(asList(1, 2), keys(LazyEnumerable.from(source)
                .whereIn(Row::v, Set.of(1, 2)).toList()));
        assertEquals(asList(null, 3), keys(LazyEnumerable.from(source)
                .whereNotIn(Row::v, Set.of(1, 2)).toList()));
        assertEquals(asList(1, 2), keys(LazyEnumerable.from(source)
                .whereIn(Row::v, List.of(1, 2)).toList()));
        assertEquals(asList(null, 3), keys(LazyEnumerable.from(source)
                .whereNotIn(Row::v, List.of(1, 2)).toList()));
    }

    @Test
    void resultItemsAreTheSameInstancesInSourceOrder() {
        Row first = new Row(new String("a"));
        Row second = new Row("b");
        Row third = new Row(new String("a"));

        List<Row> result = LazyEnumerable.from(asList(first, second, third))
                .whereIn(Row::v, asList("a")).toList();

        assertSameItems(asList(first, third), result);
    }


    @Test
    void changingTheValuesBeforeAndBetweenPassesLeavesTheResultUnchanged() {
        List<Object> list = new ArrayList<>(asList(1, 2));
        Set<Object> set = new HashSet<>(asList(1, 2));
        LazyEnumerable<Row> in = LazyEnumerable.from(rows(1, 2, 3)).whereIn(Row::v, list);
        LazyEnumerable<Row> notIn = LazyEnumerable.from(rows(1, 2, 3)).whereNotIn(Row::v, set);

        list.add(3);
        set.clear();
        List<Object> firstIn = keys(in.toList());
        List<Object> firstNotIn = keys(notIn.toList());
        list.clear();
        set.add(3);
        List<Object> secondIn = keys(in.toList());
        List<Object> secondNotIn = keys(notIn.toList());

        assertEquals(asList(1, 2), firstIn);
        assertEquals(asList(1, 2), secondIn);
        assertEquals(asList(3), firstNotIn);
        assertEquals(asList(3), secondNotIn);
        assertTrue(list.isEmpty());
        assertEquals(asList(3), new ArrayList<>(set));
    }


    @Test
    void theValuesAreIteratedExactlyOnceAtTheCallEvenWhenTheViewIsNeverRead() {
        CountingValues unread = new CountingValues(1);
        CountingValues twoPasses = new CountingValues(1);
        CountingValues notIn = new CountingValues(1);
        LazyEnumerable<Row> source = LazyEnumerable.from(rows(1, 2));

        source.whereIn(Row::v, unread);
        LazyEnumerable<Row> view = source.whereIn(Row::v, twoPasses);
        LazyEnumerable<Row> rejected = source.whereNotIn(Row::v, notIn);
        view.toList();
        view.toList();
        rejected.toList();

        assertEquals(1, unread.iteratorCalls());
        assertEquals(1, twoPasses.iteratorCalls());
        assertEquals(1, notIn.iteratorCalls());
    }

    @Test
    void theKeyFunctionRunsOncePerItemPerPass() {
        int[] calls = {0};
        LazyEnumerable<Row> view = LazyEnumerable.from(rows(1, 2, 3)).whereIn(row -> {
            calls[0]++;
            return row.v();
        }, asList(1));

        view.toList();
        assertEquals(3, calls[0]);
        view.toList();
        assertEquals(6, calls[0]);
    }


    @Test
    void aNullKeyOrNullValuesThrowBeforeTheSourceIsOpenedOrRead() {
        Function<Integer, Object> nullKey = null;
        Collection<Object> nullValues = null;
        PullCountingIterable<Integer> pulls = new PullCountingIterable<>(numbers(3));
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(numbers(3));

        NullPointerException inKey = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(pulls).whereIn(nullKey, asList(1)));
        NullPointerException notInKey = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(closing).whereNotIn(nullKey, asList(1)));
        NullPointerException inValues = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(pulls).whereIn(LazyEnumerableWhereInTest::self,
                        nullValues));
        NullPointerException notInValues = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(closing).whereNotIn(LazyEnumerableWhereInTest::self,
                        nullValues));

        assertEquals("key", inKey.getMessage());
        assertEquals("key", notInKey.getMessage());
        assertEquals("values", inValues.getMessage());
        assertEquals("values", notInValues.getMessage());
        assertEquals(0, pulls.iteratorCalls());
        assertEquals(0, pulls.nextCalls());
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }

    @Test
    void aValuesCollectionWhoseIteratorThrowsPropagatesAtTheCallBeforeAnyRead() {
        IllegalStateException failure = new IllegalStateException("values");
        Collection<Object> values = new AbstractCollection<>() {
            @Override
            public Iterator<Object> iterator() {
                throw failure;
            }

            @Override
            public int size() {
                return 1;
            }
        };
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(numbers(3));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(closing).whereIn(LazyEnumerableWhereInTest::self,
                        values));

        assertSame(failure, thrown);
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }


    @Test
    void bothFormsReadNothingUntilTheFirstElementIsAskedFor() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        LazyEnumerable.from(source).whereIn(LazyEnumerableWhereInTest::self, EVENS);
        LazyEnumerable.from(source).whereNotIn(LazyEnumerableWhereInTest::self, ODDS);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void whereInWithTakeTwoPullsExactlyFourElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereIn(LazyEnumerableWhereInTest::self, EVENS).take(2).toList();

        assertEquals(asList(2, 4), result);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereNotInWithTakeTwoPullsExactlyFourElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereNotIn(LazyEnumerableWhereInTest::self, ODDS).take(2).toList();

        assertEquals(asList(2, 4), result);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereInCallsHasNextTwiceButPullsOnceAndAllowsNextWithoutHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .whereIn(LazyEnumerableWhereInTest::self, EVENS).iterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertEquals(2, source.nextCalls());
        assertEquals(2, iterator.next());
        assertEquals(4, iterator.next());
        assertEquals(4, source.nextCalls());
    }

    @Test
    void bothFormsOnAnEmptySourcePullNothingBeyondTheFirstCheck() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(0));

        assertFalse(LazyEnumerable.from(source)
                .whereIn(LazyEnumerableWhereInTest::self, EVENS).iterator().hasNext());
        assertFalse(LazyEnumerable.from(source)
                .whereNotIn(LazyEnumerableWhereInTest::self, ODDS).iterator().hasNext());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void twoPassesReadTheSourceTwiceAndCloseItOnceEach() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(6));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source)
                .whereIn(LazyEnumerableWhereInTest::self, EVENS);

        assertEquals(asList(2, 4, 6), view.toList());
        assertEquals(1, source.closeCount());
        assertEquals(asList(2, 4, 6), view.toList());
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
    }

    @Test
    void bothFormsCloseTheSourceOnceOnEarlyStop() {
        CloseCountingSource<Integer> taken = new CloseCountingSource<>(numbers(6));
        CloseCountingSource<Integer> found = new CloseCountingSource<>(numbers(6));

        assertEquals(asList(2, 4), LazyEnumerable.from(taken)
                .whereIn(LazyEnumerableWhereInTest::self, EVENS).take(2).toList());
        assertEquals(1, LazyEnumerable.from(found)
                .whereNotIn(LazyEnumerableWhereInTest::self, EVENS).findFirst().orElseThrow());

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
                () -> LazyEnumerable.from(failing).whereIn(number -> {
                    if (number == 3) {
                        throw failure;
                    }
                    return number;
                }, EVENS).toList());
        AssertionError thrownError = assertThrows(AssertionError.class,
                () -> LazyEnumerable.from(erroring).whereNotIn(number -> {
                    if (number == 3) {
                        throw error;
                    }
                    return number;
                }, EVENS).toList());

        assertSame(failure, thrown);
        assertSame(error, thrownError);
        assertEquals(1, failing.closeCount());
        assertEquals(1, erroring.closeCount());
    }
}
