// --- about start ---
// desc: Tests the source pipes of a lazy chain: fromIterable, range, times and none, their
//   bounds, laziness, one-shot sources and close at the end.
// outline: LazySourcesTest, library pass adopted by fromIterable
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.LazyFixtures;
import org.junit.jupiter.api.Test;

/** Tests {@link LazySources} at the pipe level, with a guard of the test's own. */
class LazySourcesTest {

    private static final int MAX = Integer.MAX_VALUE;
    private static final int MIN = Integer.MIN_VALUE;

    private static <T> List<T> readAll(Pipe<T> pipe, PassGuard guard) {
        PullIterator<T> it = pipe.open(guard);
        List<T> result = new ArrayList<>();
        while (it.hasNext()) {
            result.add(it.next());
        }
        assertFalse(it.hasNext());
        return result;
    }

    private static <T> List<T> readAll(Pipe<T> pipe) {
        return readAll(pipe, new PassGuard(null));
    }

    private static <T> List<T> take(Pipe<T> pipe, int count) {
        PullIterator<T> it = pipe.open(new PassGuard(null));
        List<T> result = new ArrayList<>();
        while (result.size() < count && it.hasNext()) {
            result.add(it.next());
        }
        return result;
    }

    private static <T> void assertItems(List<T> actual, List<T> expected) {
        assertFalse(expected.isEmpty());
        assertEquals(expected.size(), actual.size());
        assertIterableEquals(expected, actual);
    }

    @Test
    void fromIterableCallsIteratorOnlyWhenThePassOpens() {
        LazyFixtures.PullCountingIterable<String> source =
                new LazyFixtures.PullCountingIterable<>(List.of("a", "b", "c"));

        Pipe<String> pipe = LazySources.fromIterable(source);

        assertEquals(0, source.iteratorCalls());
        PullIterator<String> it = pipe.open(new PassGuard(null));
        assertEquals(1, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
        assertEquals("a", it.next());
    }

    @Test
    void fromIterableRejectsNullSource() {
        assertThrows(NullPointerException.class, () -> LazySources.fromIterable(null));
    }

    @Test
    void fromIterableGivesTheSourceItemsInOrder() {
        List<String> items = List.of("a", "b", "c");

        assertItems(readAll(LazySources.fromIterable(items)), items);
    }

    @Test
    void fromIterableKeepsNullItems() {
        List<String> items = Arrays.asList("a", null, "c");

        assertItems(readAll(LazySources.fromIterable(items)), items);
    }

    @Test
    void fromIterableReadsEachPassFromTheStart() {
        List<Integer> items = List.of(1, 2, 3);
        Pipe<Integer> pipe = LazySources.fromIterable(items);

        assertItems(readAll(pipe), items);
        assertItems(readAll(pipe), items);
    }

    @Test
    void fromIterableLetsAThrowingIteratorCallPassUnwrappedAndClosesNothing() {
        IllegalStateException failure = new IllegalStateException("open failed");
        LazyFixtures.CloseCountingSource<String> closeable =
                new LazyFixtures.CloseCountingSource<>(List.of("a"));
        Iterable<String> source = () -> {
            throw failure;
        };
        PassGuard guard = new PassGuard(closeable);
        Pipe<String> pipe = LazySources.fromIterable(source);

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> pipe.open(guard));

        assertSame(failure, thrown);
        guard.closeAtStop();
        assertEquals(0, closeable.closeCount());
    }

    @Test
    void oneShotSourceFailsOnTheSecondPassWithItsOwnException() {
        List<Integer> items = List.of(1, 2, 3);
        LazyFixtures.OneShotSource<Integer> source = new LazyFixtures.OneShotSource<>(items);
        Pipe<Integer> pipe = LazySources.fromIterable(source);

        assertItems(readAll(pipe), items);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> pipe.open(new PassGuard(null)));
        assertEquals("one-shot source was already read", thrown.getMessage());
    }

    @Test
    void arrayListChangedDuringAPassFailsWithItsOwnExceptionAndClosesOnce() {
        List<Integer> items = new ArrayList<>(List.of(1, 2, 3));
        LazyFixtures.CloseCountingSource<Integer> closeable =
                new LazyFixtures.CloseCountingSource<>(items);
        PassGuard guard = new PassGuard(closeable);
        PullIterator<Integer> it = LazySources.fromIterable(items).open(guard);

        assertEquals(1, it.next());
        items.add(4);

        assertThrows(ConcurrentModificationException.class, it::next);
        assertEquals(1, closeable.closeCount());
    }

    @Test
    void fromIterableClosesTheSourceOnceWhenItRunsOut() {
        List<String> items = List.of("a", "b", "c");
        LazyFixtures.CloseCountingSource<String> source =
                new LazyFixtures.CloseCountingSource<>(items);
        PassGuard guard = new PassGuard(source);

        List<String> read = readAll(LazySources.fromIterable(source), guard);

        assertItems(read, items);
        assertEquals(1, source.closeCount());
    }

    @Test
    void fromIterableDoesNotCloseBeforeTheSourceRunsOut() {
        LazyFixtures.CloseCountingSource<String> source =
                new LazyFixtures.CloseCountingSource<>(List.of("a", "b", "c"));
        PassGuard guard = new PassGuard(source);
        PullIterator<String> it = LazySources.fromIterable(source).open(guard);

        assertEquals("a", it.next());
        assertEquals("b", it.next());

        assertEquals(0, source.closeCount());
    }

    @Test
    void rangeCountsDownIncludingBothBounds() {
        assertItems(readAll(LazySources.range(3, 1)), List.of(3, 2, 1));
    }

    @Test
    void rangeCountsUpIncludingBothBounds() {
        assertItems(readAll(LazySources.range(1, 3)), List.of(1, 2, 3));
    }

    @Test
    void rangeWithEqualBoundsGivesOneValue() {
        assertItems(readAll(LazySources.range(5, 5)), List.of(5));
    }

    @Test
    void rangeOfMaxValueAloneGivesOneValue() {
        assertItems(readAll(LazySources.range(MAX, MAX)), List.of(MAX));
    }

    @Test
    void rangeOfMinValueAloneGivesOneValue() {
        assertItems(readAll(LazySources.range(MIN, MIN)), List.of(MIN));
    }

    @Test
    void rangeOfOneValueAboveMinValueGivesOneValue() {
        assertItems(readAll(LazySources.range(MIN + 1, MIN + 1)), List.of(MIN + 1));
    }

    @Test
    void rangeEndingAtMaxValueEndsWithoutWrap() {
        assertItems(readAll(LazySources.range(MAX - 1, MAX)), List.of(MAX - 1, MAX));
    }

    @Test
    void rangeStartingAtMinValueEndsWithoutWrap() {
        assertItems(readAll(LazySources.range(MIN, MIN + 1)), List.of(MIN, MIN + 1));
    }

    @Test
    void rangeCountingDownToMinValueEndsWithoutWrap() {
        assertItems(readAll(LazySources.range(MIN + 1, MIN)), List.of(MIN + 1, MIN));
    }

    @Test
    void rangeCountingDownFromMaxValueGivesTheFirstItems() {
        assertItems(take(LazySources.range(MAX, MIN), 2), List.of(MAX, MAX - 1));
    }

    @Test
    void rangeOverTheWholeIntRangeIsLazyAndTakesTwo() {
        assertItems(take(LazySources.range(MIN, MAX), 2), List.of(MIN, MIN + 1));
    }

    @Test
    void rangeReadsEachPassFromTheStart() {
        Pipe<Integer> pipe = LazySources.range(1, 3);

        assertItems(readAll(pipe), List.of(1, 2, 3));
        assertItems(readAll(pipe), List.of(1, 2, 3));
    }

    @Test
    void timesBuildsFromTheFactoryOncePerPulledItem() {
        AtomicInteger calls = new AtomicInteger();
        Pipe<Integer> pipe = LazySources.times(3, i -> {
            calls.incrementAndGet();
            return i * 2;
        });

        assertEquals(0, calls.get());
        PullIterator<Integer> it = pipe.open(new PassGuard(null));
        assertEquals(0, calls.get());
        assertEquals(2, it.next());
        assertEquals(1, calls.get());
        assertEquals(4, it.next());
        assertEquals(6, it.next());
        assertEquals(3, calls.get());
        assertFalse(it.hasNext());
        assertEquals(3, calls.get());
    }

    @Test
    void timesWithMaxCountTakesTwoWithTwoFactoryCalls() {
        AtomicInteger calls = new AtomicInteger();

        List<Integer> read = take(LazySources.times(MAX, i -> {
            calls.incrementAndGet();
            return i;
        }), 2);

        assertItems(read, List.of(1, 2));
        assertEquals(2, calls.get());
    }

    @Test
    void timesWithCountZeroIsEmptyAndNeverCallsTheFactory() {
        AtomicInteger calls = new AtomicInteger();

        List<Integer> read = readAll(LazySources.times(0, i -> {
            calls.incrementAndGet();
            return i;
        }));

        assertEquals(0, read.size());
        assertEquals(0, calls.get());
    }

    @Test
    void timesWithNegativeCountIsEmpty() {
        assertEquals(0, readAll(LazySources.times(-5, i -> i)).size());
    }

    @Test
    void timesRejectsANullFactoryAtBuildForEveryCount() {
        assertThrows(NullPointerException.class, () -> LazySources.times(0, null));
        assertThrows(NullPointerException.class, () -> LazySources.times(3, null));
    }

    @Test
    void timesReadsEachPassFromTheStart() {
        Pipe<Integer> pipe = LazySources.times(3, i -> i * 10);

        assertItems(readAll(pipe), List.of(10, 20, 30));
        assertItems(readAll(pipe), List.of(10, 20, 30));
    }

    @Test
    void fromIterableAdoptsALibraryPassSoAnEarlyStopClosesItsSourceOnce() {
        LazyFixtures.CloseCountingSource<Integer> source =
                new LazyFixtures.CloseCountingSource<>(List.of(1, 2, 3));
        LazyEnumerable<Integer> inner = LazyEnumerable.from(source);

        List<Integer> result = LazyEnumerable.<Integer>from(() -> inner.iterator())
                .take(1).toList();

        assertEquals(List.of(1), result);
        assertEquals(1, source.closeCount());
    }

    @Test
    void noneHasNoItemInEitherPass() {
        Pipe<String> pipe = LazySources.none();

        Iterator<String> first = pipe.open(new PassGuard(null));
        assertFalse(first.hasNext());
        assertFalse(first.hasNext());
        Iterator<String> second = pipe.open(new PassGuard(null));
        assertFalse(second.hasNext());
    }
}
