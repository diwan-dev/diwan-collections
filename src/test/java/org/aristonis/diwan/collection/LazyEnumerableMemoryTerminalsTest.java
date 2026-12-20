// --- about start ---
// desc: Proves the zip, chunk, sliding and chunkWhile steps and the one-pass terminals sum,
//   reduce and implode keep only their open group or one carry over a 1,000,000-item lazy
//   source: the results are asserted first, then weak references count the retained items.
//   Every weak check has a control that keeps a strong reference and must show the items alive,
//   so the measurement can fail; allocation pressure is bounded and nothing reads the clock.
// outline: LazyEnumerableMemoryTerminalsTest, Sample, Watch
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Tests the memory of the new lazy steps and terminals, through {@link LazyEnumerable}. */
class LazyEnumerableMemoryTerminalsTest {

    private static final int SOURCE_SIZE = 1_000_000;
    private static final int RESULTS = 10;
    private static final int RUN_WINDOWS = 2;
    private static final int CHUNK = 3;
    private static final int WATCHED = 100;
    private static final int RETAINED_BOUND = 3;
    private static final int CHECKPOINT = 5_000;
    private static final int EARLY = 50;
    private static final int PRESSURE_ROUNDS = 20;
    private static final int PRESSURE_BLOCKS = 16;
    private static final int PRESSURE_BLOCK_BYTES = 1 << 20;

    /** Receives the size of each dropped block, so the allocations are not optimized away. */
    private static volatile long pressureSink;

    /** An element that is a distinct object, so a weak reference can watch it. */
    private static final class Sample {

        private final int id;

        Sample(int id) {
            this.id = id;
        }
    }

    /** Makes samples, watches the first ones weakly and keeps them strongly only on request. */
    private static final class Watch {

        private final boolean keep;
        private final List<WeakReference<Sample>> refs = new ArrayList<>();
        private final List<Sample> kept = new ArrayList<>();
        private final AtomicInteger liveAtCheckpoint = new AtomicInteger(-1);

        Watch(boolean keep) {
            this.keep = keep;
        }

        Sample make(int id) {
            Sample sample = new Sample(id);
            if (refs.size() < WATCHED) {
                refs.add(new WeakReference<>(sample));
                if (keep) {
                    kept.add(sample);
                }
            }
            return sample;
        }

        LazyEnumerable<Sample> source() {
            return LazyEnumerable.times(SOURCE_SIZE, this::make);
        }

        /** Counts the early samples still alive once, in the middle of a terminal's pass. */
        void checkpoint(Sample current) {
            if (current.id == CHECKPOINT) {
                liveAtCheckpoint.set(settle(refs.subList(0, WATCHED), RETAINED_BOUND));
            }
        }

        int liveAtCheckpoint() {
            return liveAtCheckpoint.get();
        }

        List<WeakReference<Sample>> refs() {
            return refs;
        }
    }

    /**
     * Applies allocation pressure and gc hints for a bounded number of rounds, no sleep and no
     * clock, and stops early once the live count is at or under the target.
     */
    private static int settle(List<WeakReference<Sample>> refs, int target) {
        int live = LazyFixtures.liveSamples(refs);
        for (int round = 0; round < PRESSURE_ROUNDS && live > target; round++) {
            for (int block = 0; block < PRESSURE_BLOCKS; block++) {
                pressureSink += new byte[PRESSURE_BLOCK_BYTES].length;
            }
            System.gc();
            live = LazyFixtures.liveSamples(refs);
        }
        return live;
    }

    private static LazyEnumerable<EnumerableList<EnumerableList<EnumerableList<Sample>>>> chain(
            Watch watch) {
        return watch.source()
                .<Integer, Sample>zip(LazyEnumerable.times(SOURCE_SIZE, i -> i), (a, b) -> a)
                .chunk(CHUNK)
                .sliding(2)
                .chunkWhile((window, run) -> run.size() < RUN_WINDOWS)
                .take(RESULTS);
    }

    private static List<Integer> flatIds(
            EnumerableList<EnumerableList<EnumerableList<Sample>>> result) {
        List<Integer> ids = new ArrayList<>();
        for (EnumerableList<EnumerableList<Sample>> window : result) {
            for (EnumerableList<Sample> chunk : window) {
                for (Sample sample : chunk) {
                    ids.add(sample.id);
                }
            }
        }
        return ids;
    }

    /** Reads the whole chain and returns only ids, so the frame keeps no sample alive. */
    private static List<List<Integer>> readChainIds(Watch watch) {
        List<List<Integer>> ids = new ArrayList<>();
        for (EnumerableList<EnumerableList<EnumerableList<Sample>>> r : chain(watch).toList()) {
            ids.add(flatIds(r));
        }
        return ids;
    }

    /** Pulls results from an open iterator and returns only their ids. */
    private static List<List<Integer>> drain(
            Iterator<EnumerableList<EnumerableList<EnumerableList<Sample>>>> it) {
        List<List<Integer>> ids = new ArrayList<>();
        while (it.hasNext()) {
            ids.add(flatIds(it.next()));
        }
        return ids;
    }

    /** Builds the expected ids of each result without the lazy steps. */
    private static List<List<Integer>> expectedChainIds() {
        List<List<Integer>> expected = new ArrayList<>();
        for (int k = 0; k < RESULTS; k++) {
            List<Integer> ids = new ArrayList<>();
            for (int window = RUN_WINDOWS * k; window < RUN_WINDOWS * k + RUN_WINDOWS; window++) {
                for (int chunk = window; chunk <= window + 1; chunk++) {
                    for (int e = 1; e <= CHUNK; e++) {
                        ids.add(CHUNK * chunk + e);
                    }
                }
            }
            expected.add(ids);
        }
        return expected;
    }

    private static long expectedSum() {
        return (long) SOURCE_SIZE * (SOURCE_SIZE + 1L) / 2;
    }

    @Test
    void chainOverMillionItemsGivesTheTenExpectedResults() {
        List<List<Integer>> ids = readChainIds(new Watch(false));

        assertEquals(RESULTS, ids.size());
        assertEquals(expectedChainIds(), ids);
        assertEquals(1, ids.get(0).get(0));
        assertEquals(CHUNK * (RUN_WINDOWS * RESULTS + 1), ids.get(RESULTS - 1).get(ids.get(RESULTS - 1).size() - 1));
    }

    @Test
    void chainLeavesNoItemAliveOnceReadAndAControlThatKeepsTheResultsShowsThemAlive() {
        Watch free = new Watch(false);
        List<List<Integer>> ids = readChainIds(free);
        assertEquals(expectedChainIds(), ids);
        assertTrue(free.refs().size() >= 60, "the chain read too few samples");

        int liveFree = settle(free.refs(), RETAINED_BOUND);

        assertTrue(liveFree <= RETAINED_BOUND, "retained after the chain: " + liveFree);

        Watch control = new Watch(false);
        List<EnumerableList<EnumerableList<EnumerableList<Sample>>>> held =
                chain(control).toList();
        int liveControl = settle(control.refs(), RETAINED_BOUND);

        assertTrue(liveControl > RETAINED_BOUND, "control shows too few alive: " + liveControl);
        assertEquals(RESULTS, held.size());
        Reference.reachabilityFence(held);
    }

    @Test
    void chainKeepsOnlyTheOpenGroupWhileTheIteratorIsStillOpen() {
        Watch free = new Watch(false);
        Iterator<EnumerableList<EnumerableList<EnumerableList<Sample>>>> it =
                chain(free).iterator();
        List<List<Integer>> ids = drain(it);
        assertEquals(expectedChainIds(), ids);
        List<WeakReference<Sample>> early = free.refs().subList(0, EARLY);

        int liveFree = settle(early, RETAINED_BOUND);

        assertTrue(liveFree <= RETAINED_BOUND, "early items retained by the steps: " + liveFree);
        Reference.reachabilityFence(it);

        Watch control = new Watch(false);
        Iterator<EnumerableList<EnumerableList<EnumerableList<Sample>>>> heldIt =
                chain(control).iterator();
        List<EnumerableList<EnumerableList<EnumerableList<Sample>>>> held = new ArrayList<>();
        heldIt.forEachRemaining(held::add);
        int liveControl = settle(control.refs().subList(0, EARLY), RETAINED_BOUND);

        assertTrue(liveControl > RETAINED_BOUND, "control shows too few alive: " + liveControl);
        Reference.reachabilityFence(held);
        Reference.reachabilityFence(heldIt);
    }

    @Test
    void sumOverMillionItemsKeepsOneCarry() {
        Watch free = new Watch(false);
        long total = free.source().sum(s -> {
            free.checkpoint(s);
            return s.id;
        });

        assertEquals(expectedSum(), total);
        assertTrue(free.liveAtCheckpoint() >= 0, "the checkpoint did not run");
        assertTrue(free.liveAtCheckpoint() <= RETAINED_BOUND,
                "items alive mid-pass: " + free.liveAtCheckpoint());

        Watch control = new Watch(true);
        long controlTotal = control.source().sum(s -> {
            control.checkpoint(s);
            return s.id;
        });

        assertEquals(expectedSum(), controlTotal);
        assertTrue(control.liveAtCheckpoint() > RETAINED_BOUND,
                "control shows too few alive: " + control.liveAtCheckpoint());
        Reference.reachabilityFence(control.kept);
    }

    @Test
    void reduceOverMillionItemsKeepsOneCarry() {
        Watch free = new Watch(false);
        long total = free.source().reduce(0L, (carry, s) -> {
            free.checkpoint(s);
            return carry + s.id;
        });

        assertEquals(expectedSum(), total);
        assertTrue(free.liveAtCheckpoint() >= 0, "the checkpoint did not run");
        assertTrue(free.liveAtCheckpoint() <= RETAINED_BOUND,
                "items alive mid-pass: " + free.liveAtCheckpoint());

        Watch control = new Watch(true);
        long controlTotal = control.source().reduce(0L, (carry, s) -> {
            control.checkpoint(s);
            return carry + s.id;
        });

        assertEquals(expectedSum(), controlTotal);
        assertTrue(control.liveAtCheckpoint() > RETAINED_BOUND,
                "control shows too few alive: " + control.liveAtCheckpoint());
        Reference.reachabilityFence(control.kept);
    }

    @Test
    void implodeOverMillionItemsKeepsOnlyTheOutputText() {
        Watch free = new Watch(false);
        String text = free.source().implode(s -> {
            free.checkpoint(s);
            return "x";
        }, "");

        assertEquals(SOURCE_SIZE, text.length());
        assertEquals("x".repeat(SOURCE_SIZE), text);
        assertTrue(free.liveAtCheckpoint() >= 0, "the checkpoint did not run");
        assertTrue(free.liveAtCheckpoint() <= RETAINED_BOUND,
                "items alive mid-pass: " + free.liveAtCheckpoint());

        Watch control = new Watch(true);
        String controlText = control.source().implode(s -> {
            control.checkpoint(s);
            return "x";
        }, "");

        assertEquals(SOURCE_SIZE, controlText.length());
        assertTrue(control.liveAtCheckpoint() > RETAINED_BOUND,
                "control shows too few alive: " + control.liveAtCheckpoint());
        Reference.reachabilityFence(control.kept);
    }

    @Test
    void chunkOfMaxIntOverThreeItemsAllocatesNothingFromTheSize() {
        List<EnumerableList<Integer>> chunks =
                LazyEnumerable.from(List.of(1, 2, 3)).chunk(Integer.MAX_VALUE).toList();

        assertEquals(1, chunks.size());
        assertEquals(List.of(1, 2, 3), chunks.get(0));
    }
}
