// --- about start ---
// desc: Tests that the pass guard keeps no growing list of child passes: flatMap over lazy
//   views, a long concat chain, and an early stop that ends the open inner pass once.
// outline: LazyChildPassesTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.aristonis.diwan.collection.LazyEnumerable;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.junit.jupiter.api.Test;

/** Tests that adopt and release keep the child passes of a guard bounded. */
class LazyChildPassesTest {

    private static final int OUTER_ELEMENTS = 100_000;
    private static final int CONCAT_PARTS = 10_000;
    private static final int INNER_PER_OUTER = 2;

    @Test
    void flatMapOverLazyViewsHoldsAtMostOneChildAtEveryElement() {
        PassGuard guard = new PassGuard(null);
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                LazySources.range(1, OUTER_ELEMENTS),
                n -> LazyEnumerable.from(List.of(n, -n)));
        Iterator<Integer> it = pipe.open(guard);

        int read = 0;
        int widest = 0;
        while (it.hasNext()) {
            it.next();
            read++;
            widest = Math.max(widest, guard.childCount());
        }

        assertEquals(INNER_PER_OUTER * OUTER_ELEMENTS, read);
        assertEquals(1, widest);
    }

    @Test
    void flatMapOverLazyViewsReturnsToZeroChildrenWhenTheLastInnerPassIsUsedUp() {
        PassGuard guard = new PassGuard(null);
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                LazySources.range(1, OUTER_ELEMENTS),
                n -> LazyEnumerable.from(List.of(n, -n)));
        Iterator<Integer> it = pipe.open(guard);
        List<Integer> seen = new ArrayList<>();
        while (it.hasNext()) {
            seen.add(it.next());
        }

        assertEquals(INNER_PER_OUTER * OUTER_ELEMENTS, seen.size());
        assertEquals(1, seen.get(0));
        assertEquals(-1, seen.get(1));
        assertEquals(0, guard.childCount());
    }

    @Test
    void flatMapReleasesAnEmptyInnerViewInTheSameStepSoTheCountStaysAtZero() {
        PassGuard guard = new PassGuard(null);
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                LazySources.range(1, OUTER_ELEMENTS),
                n -> n % 2 == 0
                        ? LazyEnumerable.from(List.of(n))
                        : LazyEnumerable.<Integer>empty());
        Iterator<Integer> it = pipe.open(guard);

        int read = 0;
        int widest = 0;
        while (it.hasNext()) {
            it.next();
            read++;
            widest = Math.max(widest, guard.childCount());
        }

        assertEquals(OUTER_ELEMENTS / 2, read);
        assertEquals(1, widest);
        assertEquals(0, guard.childCount());
    }

    @Test
    void longConcatChainOverLazyViewsHoldsAtMostOneChildAtEveryElement() {
        PassGuard guard = new PassGuard(null);
        Pipe<Integer> pipe = LazySources.fromIterable(List.of(0));
        for (int part = 1; part <= CONCAT_PARTS; part++) {
            pipe = LazyReshaping.concat(pipe, LazyEnumerable.from(List.of(part)));
        }
        Iterator<Integer> it = pipe.open(guard);

        List<Integer> seen = new ArrayList<>();
        int widest = 0;
        while (it.hasNext()) {
            seen.add(it.next());
            widest = Math.max(widest, guard.childCount());
        }

        assertEquals(CONCAT_PARTS + 1, seen.size());
        assertEquals(0, seen.get(0));
        assertEquals(CONCAT_PARTS, seen.get(CONCAT_PARTS));
        assertEquals(1, widest);
        assertEquals(0, guard.childCount());
    }

    @Test
    void earlyStopEndsTheOpenInnerPassOnceAndLeavesNoChild() {
        List<CloseCountingSource<Integer>> sources = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            sources.add(new CloseCountingSource<>(List.of(i, -i)));
        }
        PassGuard guard = new PassGuard(null);
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                LazySources.range(0, sources.size() - 1),
                index -> LazyEnumerable.from(sources.get(index)));
        Iterator<Integer> it = pipe.open(guard);

        assertTrue(it.hasNext());
        assertEquals(1, it.next());
        assertEquals(1, guard.childCount());
        guard.closeAtStop();
        guard.closeAtStop();

        assertEquals(1, sources.get(0).closeCount());
        assertEquals(1, sources.stream().mapToInt(CloseCountingSource::closeCount).sum());
        assertEquals(0, guard.childCount());
    }
}
