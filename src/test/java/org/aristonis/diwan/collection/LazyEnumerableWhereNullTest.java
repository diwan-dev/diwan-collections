// --- about start ---
// desc: Tests that whereNull and the two whereNotNull forms on a lazy view match the list
//   results and read the source lazily.
// outline: list parity, null key function, take, laziness, closing, overload pick
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableWhereNullTest {

    private record Row(Object v) {}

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

    private static Integer oddIsNull(Integer number) {
        return number % 2 == 1 ? null : number;
    }

    private static void assertSameItems(List<?> expected, List<?> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    // parity with the list

    @Test
    void whereNullAndWhereNotNullGiveTheListResultOnEveryRow() {
        List<List<Row>> sources = asList(
                rows(null, 0, "", false, asList(), "null", "0", 1),
                rows(null, null),
                rows(1, 2),
                rows());

        for (List<Row> source : sources) {
            EnumerableList<Row> list = EnumerableList.of(source);

            assertSameItems(list.whereNull(Row::v),
                    LazyEnumerable.from(source).whereNull(Row::v).toList());
            assertSameItems(list.whereNotNull(Row::v),
                    LazyEnumerable.from(source).whereNotNull(Row::v).toList());
        }
    }

    @Test
    void whereNotNullGivesTheListResultWithNullItemsInEveryPosition() {
        Row zero = new Row(0);
        Row empty = new Row("");
        List<Row> source = asList(null, zero, null, empty, new Row(false), null);

        List<Row> result = LazyEnumerable.from(source).whereNotNull().toList();

        assertSameItems(EnumerableList.of(source).whereNotNull(), result);
        assertEquals(3, result.size());
        assertSame(zero, result.get(0));
        assertSame(empty, result.get(1));
        assertTrue(LazyEnumerable.from(asList((Row) null, null)).whereNotNull().toList()
                .isEmpty());
    }

    @Test
    void whereNullWithANullSafeKeyMatchesANullItem() {
        List<Row> source = asList(new Row(1), null);

        List<Row> result = LazyEnumerable.from(source)
                .whereNull(row -> row == null ? null : row.v()).toList();

        assertSameItems(asList((Row) null), result);
    }


    @Test
    void whereNullAndWhereNotNullWithNullKeyThrowBeforeTheSourceIsOpenedOrRead() {
        Function<Integer, Object> nullKey = null;
        PullCountingIterable<Integer> pulls = new PullCountingIterable<>(numbers(3));
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(numbers(3));

        NullPointerException first = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(pulls).whereNull(nullKey));
        NullPointerException second = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(closing).whereNotNull(nullKey));

        assertEquals("key", first.getMessage());
        assertEquals("key", second.getMessage());
        assertEquals(0, pulls.iteratorCalls());
        assertEquals(0, pulls.nextCalls());
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }

    // read rule

    @Test
    void theThreeFormsReadNothingUntilTheFirstElementIsAskedFor() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        LazyEnumerable.from(source).whereNull(LazyEnumerableWhereNullTest::oddIsNull);
        LazyEnumerable.from(source).whereNotNull(LazyEnumerableWhereNullTest::oddIsNull);
        LazyEnumerable.from(source).whereNotNull();

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void whereNullWithTakeTwoPullsExactlyThreeElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereNull(LazyEnumerableWhereNullTest::oddIsNull).take(2).toList();

        assertEquals(asList(1, 3), result);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void whereNotNullKeyWithTakeTwoPullsExactlyFourElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .whereNotNull(LazyEnumerableWhereNullTest::oddIsNull).take(2).toList();

        assertEquals(asList(2, 4), result);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereNotNullWithTakeTwoPullsExactlyTwoMatches() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source).whereNotNull().take(2).toList();

        assertEquals(asList(1, 2), result);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void whereNullCallsHasNextTwiceButPullsOnceAndAllowsNextWithoutHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .whereNull(LazyEnumerableWhereNullTest::oddIsNull).iterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertEquals(1, source.nextCalls());
        assertEquals(1, iterator.next());
        assertEquals(3, iterator.next());
        assertEquals(3, source.nextCalls());
    }

    @Test
    void theThreeFormsOnAnEmptySourcePullNothingBeyondTheFirstCheck() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(0));

        assertFalse(LazyEnumerable.from(source)
                .whereNull(LazyEnumerableWhereNullTest::oddIsNull).iterator().hasNext());
        assertFalse(LazyEnumerable.from(source)
                .whereNotNull(LazyEnumerableWhereNullTest::oddIsNull).iterator().hasNext());
        assertFalse(LazyEnumerable.from(source).whereNotNull().iterator().hasNext());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void theThreeFormsCloseTheSourceOnceAtTheEndOfThePassAndOnEarlyStop() {
        CloseCountingSource<Integer> nulls = new CloseCountingSource<>(numbers(6));
        CloseCountingSource<Integer> others = new CloseCountingSource<>(numbers(6));
        CloseCountingSource<Integer> items = new CloseCountingSource<>(numbers(6));
        CloseCountingSource<Integer> found = new CloseCountingSource<>(numbers(6));

        assertEquals(asList(1, 3, 5), LazyEnumerable.from(nulls)
                .whereNull(LazyEnumerableWhereNullTest::oddIsNull).toList());
        assertEquals(asList(2, 4, 6), LazyEnumerable.from(others)
                .whereNotNull(LazyEnumerableWhereNullTest::oddIsNull).toList());
        assertEquals(asList(1, 2), LazyEnumerable.from(items).whereNotNull().take(2).toList());
        assertEquals(2, LazyEnumerable.from(found)
                .whereNotNull(LazyEnumerableWhereNullTest::oddIsNull).findFirst().orElseThrow());

        assertEquals(1, nulls.closeCount());
        assertEquals(1, others.closeCount());
        assertEquals(1, items.closeCount());
        assertEquals(1, found.closeCount());
    }


    @Test
    void aThrowingKeyFunctionIsRethrownAsTheSameInstanceAndTheSourceClosesOnce() {
        RuntimeException failure = new IllegalStateException("boom");
        AssertionError error = new AssertionError("fatal");
        CloseCountingSource<Integer> nulls = new CloseCountingSource<>(numbers(5));
        CloseCountingSource<Integer> others = new CloseCountingSource<>(numbers(5));
        AtomicInteger nullCalls = new AtomicInteger();
        AtomicInteger otherCalls = new AtomicInteger();

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> LazyEnumerable.from(nulls).whereNull(number -> {
                    if (nullCalls.incrementAndGet() == 3) {
                        throw failure;
                    }
                    return number;
                }).toList());
        AssertionError thrownError = assertThrows(AssertionError.class,
                () -> LazyEnumerable.from(others).whereNotNull(number -> {
                    if (otherCalls.incrementAndGet() == 3) {
                        throw error;
                    }
                    return number;
                }).toList());

        assertSame(failure, thrown);
        assertSame(error, thrownError);
        assertEquals(1, nulls.closeCount());
        assertEquals(1, others.closeCount());
    }

    @Test
    void twoPassesReadTheSourceTwiceAndCloseItOnceEach() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(6));
        AtomicInteger keyCalls = new AtomicInteger();
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).whereNull(number -> {
            keyCalls.incrementAndGet();
            return oddIsNull(number);
        });

        assertEquals(asList(1, 3, 5), view.toList());
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
        assertEquals(6, keyCalls.get());
        assertEquals(asList(1, 3, 5), view.toList());
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
        assertEquals(12, keyCalls.get());
    }

    @Test
    void whereNotNullResolvesWithALambdaAMethodReferenceAndNoArgument() {
        LazyEnumerable<Row> view = LazyEnumerable.from(rows(1, null));

        assertEquals(1, view.whereNotNull(row -> row.v()).toList().size());
        assertEquals(1, view.whereNotNull(Row::v).toList().size());
        assertEquals(2, view.whereNotNull().toList().size());
    }
}
