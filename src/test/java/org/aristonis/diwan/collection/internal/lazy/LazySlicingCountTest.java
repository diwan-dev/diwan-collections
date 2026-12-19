// --- about start ---
// desc: Tests of the count slicing pipes: pull counts, negative and extreme counts, close timing.
// outline: take and skip tests; CountingSource helper
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LazySlicingCountTest {

    /** A source of 1..size that counts opens, pulls and closes. */
    private static final class CountingSource implements Pipe<Integer>, AutoCloseable {

        private final int size;
        final AtomicInteger opens = new AtomicInteger();
        final AtomicInteger pulls = new AtomicInteger();
        final AtomicInteger closes = new AtomicInteger();

        CountingSource(int size) {
            this.size = size;
        }

        @Override
        public void close() {
            closes.incrementAndGet();
        }

        @Override
        public PullIterator<Integer> open(PassGuard guard) {
            opens.incrementAndGet();
            guard.markStarted();
            return new PullIterator<>(guard) {
                private int index;

                @Override
                boolean advance() {
                    if (index >= size) {
                        return false;
                    }
                    pulls.incrementAndGet();
                    setNext(++index);
                    return true;
                }
            };
        }
    }

    private static List<Integer> drain(PullIterator<Integer> it) {
        List<Integer> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    private static PullIterator<Integer> open(Pipe<Integer> pipe, CountingSource source) {
        return pipe.open(new PassGuard(source));
    }

    private static List<Integer> expected(Integer... items) {
        List<Integer> out = List.of(items);
        assertFalse(out.isEmpty());
        return out;
    }

    @Test
    void takeStopsWithoutAnExtraPullAfterTheLastWantedItem() {
        CountingSource source = new CountingSource(20);
        PullIterator<Integer> it = open(LazySlicing.take(source, 10), source);

        for (int i = 1; i <= 10; i++) {
            assertEquals(i, it.next());
        }

        assertFalse(it.hasNext());
        assertEquals(10, source.pulls.get());
    }

    @Test
    void takeOverShorterSourceGivesAllItems() {
        CountingSource source = new CountingSource(4);

        List<Integer> result = drain(open(LazySlicing.take(source, 10), source));

        assertEquals(expected(1, 2, 3, 4), result);
        assertEquals(1, source.closes.get());
    }

    @Test
    void takeClosesTheSourceOnceWhenTheNthItemIsReached() {
        CountingSource source = new CountingSource(20);
        PullIterator<Integer> it = open(LazySlicing.take(source, 5), source);

        for (int i = 0; i < 4; i++) {
            it.next();
        }
        assertEquals(0, source.closes.get());
        it.next();

        assertEquals(1, source.closes.get());
        assertFalse(it.hasNext());
        assertEquals(1, source.closes.get());
    }

    @Test
    void takeZeroNeverOpensOrClosesTheSource() {
        CountingSource source = new CountingSource(3);

        List<Integer> result = drain(open(LazySlicing.take(source, 0), source));

        assertTrue(result.isEmpty());
        assertEquals(0, source.opens.get());
        assertEquals(0, source.closes.get());
    }

    @Test
    void skipPullsNothingWhenBuiltAndDropsOnTheFirstPull() {
        CountingSource source = new CountingSource(20);
        PullIterator<Integer> it = open(LazySlicing.skip(source, 10), source);
        assertEquals(0, source.pulls.get());

        PullIterator<Integer> two = open(
                LazySlicing.take(LazySlicing.skip(source, 10), 2), source);
        List<Integer> result = drain(two);

        assertEquals(expected(11, 12), result);
        assertEquals(12, source.pulls.get());
    }

    @Test
    void negativeTakeAndSkipGiveTheLastTwoAfterReadingAllSix() {
        for (boolean isTake : new boolean[] {true, false}) {
            CountingSource source = new CountingSource(6);
            Pipe<Integer> pipe = isTake
                    ? LazySlicing.take(source, -2) : LazySlicing.skip(source, -2);
            PullIterator<Integer> it = open(pipe, source);

            Integer first = it.next();

            assertEquals(6, source.pulls.get());
            assertEquals(5, first);
            assertEquals(expected(6), drain(it));
        }
    }

    @Test
    void negativeCountLargerThanTheSourceGivesAllItems() {
        CountingSource takeSource = new CountingSource(2);
        CountingSource skipSource = new CountingSource(2);

        assertEquals(expected(1, 2), drain(open(LazySlicing.take(takeSource, -5), takeSource)));
        assertEquals(expected(1, 2), drain(open(LazySlicing.skip(skipSource, -5), skipSource)));
    }

    @Test
    void skipZeroGivesTheWholeSource() {
        CountingSource source = new CountingSource(3);

        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.skip(source, 0), source)));
    }

    @Test
    void minValueCountsGiveAllThreeItemsAndEnd() {
        CountingSource takeSource = new CountingSource(3);
        CountingSource skipSource = new CountingSource(3);

        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.take(takeSource, Integer.MIN_VALUE), takeSource)));
        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.skip(skipSource, Integer.MIN_VALUE), skipSource)));
    }

    @Test
    void negativeMaxValueCountsGiveAllThreeItemsWithoutAllocatingFromTheCount() {
        CountingSource takeSource = new CountingSource(3);
        CountingSource skipSource = new CountingSource(3);

        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.take(takeSource, -Integer.MAX_VALUE), takeSource)));
        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.skip(skipSource, -Integer.MAX_VALUE), skipSource)));
    }

    @Test
    void takeMaxValueGivesAllThreeItemsAndEnds() {
        CountingSource source = new CountingSource(3);

        assertEquals(expected(1, 2, 3),
                drain(open(LazySlicing.take(source, Integer.MAX_VALUE), source)));
        assertEquals(1, source.closes.get());
    }

    @Test
    void skipMaxValueDropsAllThreeItemsAndEnds() {
        CountingSource source = new CountingSource(3);

        List<Integer> result = drain(open(LazySlicing.skip(source, Integer.MAX_VALUE), source));

        assertTrue(result.isEmpty());
        assertEquals(3, source.pulls.get());
        assertEquals(1, source.closes.get());
    }
}
