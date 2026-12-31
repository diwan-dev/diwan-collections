// --- about start ---
// desc: Tests of the predicate slicing pipes: pull counts, null elements, close at stop.
// outline: takeWhile, takeUntil, skipWhile, skipUntil tests; CountingSource helper
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LazySlicingWhileTest {

    /** A source of the given elements that counts pulls and closes. */
    private static final class CountingSource implements Pipe<Integer>, AutoCloseable {

        private final List<Integer> items;
        final AtomicInteger pulls = new AtomicInteger();
        final AtomicInteger closes = new AtomicInteger();

        CountingSource(List<Integer> items) {
            this.items = items;
        }

        static CountingSource range(int size) {
            List<Integer> items = new ArrayList<>();
            for (int i = 1; i <= size; i++) {
                items.add(i);
            }
            return new CountingSource(items);
        }

        @Override
        public void close() {
            closes.incrementAndGet();
        }

        @Override
        public PullIterator<Integer> open(PassGuard guard) {
            guard.markStarted();
            return new PullIterator<>(guard) {
                private int index;

                @Override
                boolean advance() {
                    if (index >= items.size()) {
                        return false;
                    }
                    pulls.incrementAndGet();
                    setNext(items.get(index++));
                    return true;
                }
            };
        }
    }

    private static List<Integer> drain(Pipe<Integer> pipe, CountingSource source) {
        PullIterator<Integer> it = pipe.open(new PassGuard(source));
        List<Integer> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    private static List<Integer> first(Pipe<Integer> pipe, CountingSource source) {
        PullIterator<Integer> it = pipe.open(new PassGuard(source));
        List<Integer> out = new ArrayList<>();
        out.add(it.next());
        return out;
    }

    private static List<Integer> upTo(int last) {
        List<Integer> out = new ArrayList<>();
        for (int i = 1; i <= last; i++) {
            out.add(i);
        }
        return out;
    }

    @Test
    void takeWhileStopsAtFirstRefusedAndPullsItOnce() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.takeWhile(source, x -> x < 10), source);

        assertEquals(upTo(9), result);
        assertEquals(10, source.pulls.get());
    }

    @Test
    void takeWhileThatRefusesFirstGivesNothingAfterOnePull() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.takeWhile(source, x -> x == 0), source);

        assertTrue(result.isEmpty());
        assertEquals(1, source.pulls.get());
    }

    @Test
    void takeWhileClosesSourceOnceAtStop() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.takeWhile(source, x -> x < 10), source);

        assertEquals(9, result.size());
        assertEquals(1, source.closes.get());
    }

    @Test
    void takeWhilePassesNullElementToPredicate() {
        CountingSource source = new CountingSource(Arrays.asList(1, null, 3));

        List<Integer> result = drain(LazySlicingWhile.takeWhile(source, x -> x != null), source);

        assertEquals(Arrays.asList(1), result);
        assertEquals(2, source.pulls.get());
    }

    @Test
    void takeWhileYieldsNullElementWhenAccepted() {
        CountingSource source = new CountingSource(Arrays.asList(1, null, 3));

        List<Integer> result = drain(LazySlicingWhile.takeWhile(source, x -> true), source);

        assertEquals(3, result.size());
        assertEquals(Arrays.asList(1, null, 3), result);
    }

    @Test
    void takeUntilStopsAtFirstAcceptedAndPullsItOnce() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.takeUntil(source, x -> x == 10), source);

        assertEquals(upTo(9), result);
        assertEquals(10, source.pulls.get());
        assertEquals(1, source.closes.get());
    }

    @Test
    void takeUntilThatNeverAcceptsGivesAllElements() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.takeUntil(source, x -> x == 99), source);

        assertEquals(20, result.size());
        assertEquals(upTo(20), result);
        assertEquals(20, source.pulls.get());
        assertEquals(1, source.closes.get());
    }

    @Test
    void takeUntilPassesNullElementToPredicate() {
        CountingSource source = new CountingSource(Arrays.asList(1, null, 3));

        List<Integer> result = drain(LazySlicingWhile.takeUntil(source, x -> x == null), source);

        assertEquals(Arrays.asList(1), result);
        assertEquals(2, source.pulls.get());
    }

    @Test
    void skipWhileDropsOnFirstPullAndYieldsRefusedElement() {
        CountingSource source = CountingSource.range(20);
        Pipe<Integer> pipe = LazySlicingWhile.skipWhile(source, x -> x < 10);

        PullIterator<Integer> it = pipe.open(new PassGuard(source));
        assertEquals(0, source.pulls.get());
        List<Integer> result = List.of(it.next());

        assertEquals(1, result.size());
        assertEquals(Arrays.asList(10), result);
        assertEquals(10, source.pulls.get());
    }

    @Test
    void skipWhileStopsDroppingAfterFirstRefused() {
        CountingSource source = CountingSource.range(5);

        List<Integer> result = drain(LazySlicingWhile.skipWhile(source, x -> x == 1 || x == 3),
                source);

        assertEquals(4, result.size());
        assertEquals(Arrays.asList(2, 3, 4, 5), result);
    }

    @Test
    void skipWhileFirstElementRefusedPullsTwo() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = first(LazySlicingWhile.skipWhile(source, x -> x == 1), source);

        assertEquals(1, result.size());
        assertEquals(Arrays.asList(2), result);
        assertEquals(2, source.pulls.get());
    }

    @Test
    void skipWhilePassesNullElementToPredicate() {
        CountingSource source = new CountingSource(Arrays.asList(null, 2, 3));

        List<Integer> result = drain(LazySlicingWhile.skipWhile(source, x -> x == null), source);

        assertEquals(2, result.size());
        assertEquals(Arrays.asList(2, 3), result);
    }

    @Test
    void skipUntilDropsUntilAcceptedAndYieldsIt() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = first(LazySlicingWhile.skipUntil(source, x -> x == 10), source);

        assertEquals(1, result.size());
        assertEquals(Arrays.asList(10), result);
        assertEquals(10, source.pulls.get());
    }

    @Test
    void skipUntilYieldsAllAfterAccepted() {
        CountingSource source = CountingSource.range(6);

        List<Integer> result = drain(LazySlicingWhile.skipUntil(source, x -> x == 4), source);

        assertEquals(3, result.size());
        assertEquals(Arrays.asList(4, 5, 6), result);
    }

    @Test
    void skipUntilThatNeverAcceptsGivesNothing() {
        CountingSource source = CountingSource.range(20);

        List<Integer> result = drain(LazySlicingWhile.skipUntil(source, x -> x == 99), source);

        assertTrue(result.isEmpty());
        assertEquals(20, source.pulls.get());
        assertEquals(1, source.closes.get());
    }

    @Test
    void skipUntilPassesNullElementToPredicate() {
        CountingSource source = new CountingSource(Arrays.asList(1, null, 3));

        List<Integer> result = drain(LazySlicingWhile.skipUntil(source, x -> x == null), source);

        assertEquals(2, result.size());
        assertEquals(Arrays.asList(null, 3), result);
    }
}
