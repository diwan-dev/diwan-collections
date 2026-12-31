// --- about start ---
// desc: Proves the lazy steps hold O(1) elements: a deterministic pull bound over a
//   1,000,000-item source, an exact pull count for take(10), and a weak-reference check for
//   takeLast(3) that has a control which can fail; the weak check uses bounded allocation pressure
//   and a majority bound, not an exact zero.
// outline: LazyEnumerableMemoryTest, CountingSource, Sample, SampleSource
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** Tests that the lazy steps hold O(1) elements, through the public {@link LazyEnumerable}. */
class LazyEnumerableMemoryTest {

    private static final int SOURCE_SIZE = 1_000_000;
    private static final int SKIPPED = 5;
    private static final int CHAIN_TAKE = 400_000;
    private static final int TAKE_FIRST = 10;
    private static final int TAIL = 3;
    private static final int LARGE_SOURCE = 200_000;
    private static final int WATCHED = 100;
    private static final int PRESSURE_ROUNDS = 20;
    private static final int PRESSURE_BLOCKS = 16;
    private static final int PRESSURE_BLOCK_BYTES = 1 << 20;

    /** Receives the size of each dropped block, so the allocations are not optimized away. */
    private static volatile long pressureSink;

    /** A source of 1..size that counts each element it hands out and keeps none of them. */
    private static final class CountingSource implements Iterable<Integer> {

        private final int size;
        private final AtomicLong pulls = new AtomicLong();

        CountingSource(int size) {
            this.size = size;
        }

        long pulls() {
            return pulls.get();
        }

        @Override
        public Iterator<Integer> iterator() {
            return new Iterator<>() {
                private int next = 1;

                @Override
                public boolean hasNext() {
                    return next <= size;
                }

                @Override
                public Integer next() {
                    if (next > size) {
                        throw new NoSuchElementException();
                    }
                    pulls.incrementAndGet();
                    return next++;
                }
            };
        }
    }

    /** An element that is a distinct object, so a weak reference can watch it. */
    private static final class Sample {

        private final int id;

        Sample(int id) {
            this.id = id;
        }
    }

    /** A source of new samples that watches the first ones weakly and holds none strongly. */
    private static final class SampleSource implements Iterable<Sample> {

        private final int size;
        private final List<WeakReference<Sample>> watched = new ArrayList<>();

        SampleSource(int size) {
            this.size = size;
        }

        List<WeakReference<Sample>> watched() {
            return watched;
        }

        @Override
        public Iterator<Sample> iterator() {
            return new Iterator<>() {
                private int next = 1;

                @Override
                public boolean hasNext() {
                    return next <= size;
                }

                @Override
                public Sample next() {
                    if (next > size) {
                        throw new NoSuchElementException();
                    }
                    Sample sample = new Sample(next++);
                    if (watched.size() < WATCHED) {
                        watched.add(new WeakReference<>(sample));
                    }
                    return sample;
                }
            };
        }
    }

    private static int liveWatched(List<WeakReference<Sample>> watched) {
        return LazyFixtures.liveSamples(watched);
    }

    /**
     * Applies allocation pressure and gc hints for a bounded number of rounds, no sleep and no
     * clock, and stops early once most samples are collected. A collector may ignore a single
     * hint, so the callers check a majority rather than an exact zero.
     */
    private static int collectUnderPressure(List<WeakReference<Sample>> watched) {
        int live = liveWatched(watched);
        for (int round = 0; round < PRESSURE_ROUNDS && live >= WATCHED / 2; round++) {
            for (int block = 0; block < PRESSURE_BLOCKS; block++) {
                pressureSink += new byte[PRESSURE_BLOCK_BYTES].length;
            }
            System.gc();
            live = liveWatched(watched);
        }
        return live;
    }

    private static List<Sample> readTail(SampleSource source) {
        return LazyEnumerable.from(source).takeLast(TAIL).toList();
    }

    @Test
    void fiveStepChainNeverPullsAheadOfWhatTheNextItemNeeds() {
        CountingSource source = new CountingSource(SOURCE_SIZE);
        AtomicInteger tapped = new AtomicInteger();
        Iterator<Integer> it = LazyEnumerable.from(source)
                .filter(n -> n % 2 == 0)
                .map(n -> n / 2)
                .tapEach(v -> tapped.incrementAndGet())
                .skipWhile(v -> v <= SKIPPED)
                .take(CHAIN_TAKE)
                .iterator();

        int handed = 0;
        while (it.hasNext()) {
            int value = it.next();
            handed++;
            assertEquals(SKIPPED + handed, value);
            assertEquals(2L * (SKIPPED + handed), source.pulls());
            assertEquals(SKIPPED + handed, tapped.get());
        }

        assertEquals(CHAIN_TAKE, handed);
        assertEquals(2L * (SKIPPED + CHAIN_TAKE), source.pulls());
    }

    @Test
    void takeTenOverMillionItemsPullsExactlyTen() {
        CountingSource source = new CountingSource(SOURCE_SIZE);

        List<Integer> result = LazyEnumerable.from(source).take(TAKE_FIRST).toList();

        assertEquals(TAKE_FIRST, result.size());
        assertEquals(1, result.get(0));
        assertEquals(TAKE_FIRST, result.get(TAKE_FIRST - 1));
        assertEquals(TAKE_FIRST, source.pulls());
    }

    @Test
    void takeTenAfterFilterPullsOnlyTheSkippedElementsPlusTen() {
        CountingSource source = new CountingSource(SOURCE_SIZE);

        List<Integer> result = LazyEnumerable.from(source)
                .filter(n -> n % 2 == 0)
                .take(TAKE_FIRST)
                .toList();

        assertEquals(TAKE_FIRST, result.size());
        assertEquals(2, result.get(0));
        assertEquals(2 * TAKE_FIRST, result.get(TAKE_FIRST - 1));
        assertEquals(2L * TAKE_FIRST, source.pulls());
    }

    @Test
    void heldToListRetainsTheSamplesSoTheWeakCheckCanFail() {
        SampleSource source = new SampleSource(LARGE_SOURCE);
        List<Sample> held = LazyEnumerable.from(source).toList();
        assertEquals(LARGE_SOURCE, held.size());
        assertEquals(WATCHED, source.watched().size());

        int live = collectUnderPressure(source.watched());

        assertEquals(WATCHED, live);
        assertSame(held.get(0), source.watched().get(0).get());
        Reference.reachabilityFence(held);
    }

    @Test
    void takeLastThreeKeepsOnlyTheLastThreeAndLetsEarlySamplesBeCollected() {
        SampleSource source = new SampleSource(LARGE_SOURCE);
        List<Sample> tail = readTail(source);
        assertEquals(TAIL, tail.size());
        assertEquals(WATCHED, source.watched().size());
        assertEquals(LARGE_SOURCE - TAIL + 1, tail.get(0).id);
        assertEquals(LARGE_SOURCE, tail.get(TAIL - 1).id);

        int live = collectUnderPressure(source.watched());

        assertFalse(source.watched().isEmpty());
        assertTrue(live < WATCHED / 2, "early samples are still retained: " + live);
        assertEquals(LARGE_SOURCE, tail.get(TAIL - 1).id);
    }
}
