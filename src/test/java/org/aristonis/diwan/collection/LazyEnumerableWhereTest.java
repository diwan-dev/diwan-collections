// --- about start ---
// desc: Tests that where on a lazy view matches the list result and reads the source lazily.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableWhereTest {

    private enum Color { RED, GREEN }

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

    private static boolean isEven(Integer number) {
        return number % 2 == 0;
    }

    // same result as the list

    @Test
    void whereGivesTheListResultOnEveryRow() {
        List<List<Row>> sources = asList(
                rows(1, 2, 3, "3", 4),
                rows(5, 5L, 1, 1.0, Color.RED, "RED", 0, "3"),
                rows(0, "", false, asList(), "null", null, 1),
                rows(0.0, -0.0, Double.NaN, new BigDecimal("1.0"), new BigDecimal("1.00")),
                rows());
        List<Object> values = asList(3, "3", 5, 5L, 1.0, Color.RED, "RED", null, 0, -0.0,
                Double.NaN, new BigDecimal("1.00"));

        for (List<Row> source : sources) {
            for (Object value : values) {
                EnumerableList<Row> expected = EnumerableList.of(source).where(Row::v, value);

                List<Row> actual = LazyEnumerable.from(source).where(Row::v, value).toList();

                assertEquals(expected.size(), actual.size());
                for (int i = 0; i < expected.size(); i++) {
                    assertSame(expected.get(i), actual.get(i));
                }
            }
        }
    }

    @Test
    void whereWithNullValueKeepsOnlyTheNullKeyRows() {
        List<Row> source = rows(0, "", false, null, "null");

        List<Row> result = LazyEnumerable.from(source).where(Row::v, null).toList();

        assertEquals(1, result.size());
        assertSame(source.get(3), result.get(0));
    }

    @Test
    void whereOnAnEmptySourceIsEmpty() {
        assertTrue(LazyEnumerable.<Row>empty().where(Row::v, 1).toList().isEmpty());
    }

    @Test
    void whereHandsANullItemToTheKeyFunction() {
        List<Row> source = asList(new Row(1), null);

        List<Row> result = LazyEnumerable.from(source)
                .where(row -> row == null ? "none" : row.v(), "none").toList();

        assertEquals(asList((Row) null), result);
    }

    // null key function

    @Test
    void whereWithNullKeyThrowsBeforeTheSourceIsOpenedOrRead() {
        PullCountingIterable<Integer> pulls = new PullCountingIterable<>(numbers(3));
        CloseCountingSource<Integer> closing = new CloseCountingSource<>(numbers(3));

        NullPointerException first = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(pulls).where(null, 1));
        NullPointerException second = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(closing).where(null, 1));

        assertEquals("key", first.getMessage());
        assertEquals("key", second.getMessage());
        assertEquals(0, pulls.iteratorCalls());
        assertEquals(0, pulls.nextCalls());
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }

    // read rule

    @Test
    void whereReadsNothingUntilTheFirstElementIsAskedFor() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));
        AtomicInteger keyCalls = new AtomicInteger();

        LazyEnumerable<Integer> view = LazyEnumerable.from(source).where(number -> {
            keyCalls.incrementAndGet();
            return isEven(number);
        }, true);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
        assertEquals(0, keyCalls.get());
        assertNotNull(view);
    }

    @Test
    void whereWithTakeTwoPullsExactlyFourElements() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));

        List<Integer> result = LazyEnumerable.from(source)
                .where(LazyEnumerableWhereTest::isEven, true).take(2).toList();

        assertEquals(asList(2, 4), result);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereCallsHasNextTwiceButPullsOnceAndAllowsNextWithoutHasNext() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(10));
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .where(LazyEnumerableWhereTest::isEven, true).iterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertEquals(2, source.nextCalls());
        assertEquals(2, iterator.next());
        assertEquals(4, iterator.next());
        assertEquals(4, source.nextCalls());
    }

    @Test
    void whereOnAnEmptySourcePullsNothingBeyondTheFirstCheck() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(numbers(0));

        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .where(LazyEnumerableWhereTest::isEven, true).iterator();

        assertFalse(iterator.hasNext());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void whereCallsTheKeyFunctionOncePerElementPerPass() {
        AtomicInteger keyCalls = new AtomicInteger();
        CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(5));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).where(number -> {
            keyCalls.incrementAndGet();
            return isEven(number);
        }, true);

        assertEquals(asList(2, 4), view.toList());
        assertEquals(5, keyCalls.get());
        assertEquals(asList(2, 4), view.toList());
        assertEquals(10, keyCalls.get());
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
    }

    // closing

    @Test
    void whereClosesTheSourceOnceAtTheEndOfThePass() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(6));

        List<Integer> result = LazyEnumerable.from(source)
                .where(LazyEnumerableWhereTest::isEven, true).toList();

        assertEquals(asList(2, 4, 6), result);
        assertEquals(1, source.closeCount());
    }

    @Test
    void whereClosesTheSourceOnceOnEarlyTakeAndOnFindFirst() {
        CloseCountingSource<Integer> taken = new CloseCountingSource<>(numbers(10));
        CloseCountingSource<Integer> found = new CloseCountingSource<>(numbers(10));

        List<Integer> two = LazyEnumerable.from(taken)
                .where(LazyEnumerableWhereTest::isEven, true).take(2).toList();
        Integer first = LazyEnumerable.from(found)
                .where(LazyEnumerableWhereTest::isEven, true).findFirst().orElseThrow();

        assertEquals(asList(2, 4), two);
        assertEquals(2, first);
        assertEquals(1, taken.closeCount());
        assertEquals(1, found.closeCount());
    }

    @Test
    void whereRethrowsTheSameKeyFailureAndClosesOnce() {
        for (Throwable failure : asList(new IllegalStateException("key"),
                new AssertionError("key"))) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(numbers(5));
            AtomicInteger calls = new AtomicInteger();
            LazyEnumerable<Integer> view = LazyEnumerable.from(source).where(number -> {
                if (calls.incrementAndGet() == 3) {
                    if (failure instanceof Error error) {
                        throw error;
                    }
                    throw (RuntimeException) failure;
                }
                return number;
            }, 1);

            Throwable thrown = assertThrows(Throwable.class, view::toList);

            assertSame(failure, thrown);
            assertEquals(1, source.closeCount());
        }
    }
}
