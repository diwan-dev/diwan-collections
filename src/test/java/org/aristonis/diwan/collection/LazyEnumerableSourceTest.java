// --- about start ---
// desc: Tests that a lazy view is as re-iterable as its source and fails as its source fails.
// outline: LazyEnumerableSourceTest
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PagedSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableSourceTest {

    private static final List<Integer> SIX = List.of(1, 2, 3, 4, 5, 6);

    /** One step applied to a view, with the items it must give over {@link #SIX}. */
    private record Step(
            String name,
            Function<LazyEnumerable<Integer>, LazyEnumerable<Integer>> apply,
            List<Integer> expected) {
    }

    private static List<Step> steps() {
        return List.of(
                new Step("filter", v -> v.filter(x -> x % 2 == 0), List.of(2, 4, 6)),
                new Step("reject", v -> v.reject(x -> x % 2 == 0), List.of(1, 3, 5)),
                new Step("map", v -> v.map(x -> x * 10), List.of(10, 20, 30, 40, 50, 60)),
                new Step("flatMap", v -> v.flatMap(x -> List.of(x, -x)),
                        List.of(1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6)),
                new Step("tapEach", v -> v.tapEach(x -> { }), List.of(1, 2, 3, 4, 5, 6)),
                new Step("concat", v -> v.concat(List.of(7, 8)),
                        List.of(1, 2, 3, 4, 5, 6, 7, 8)),
                new Step("take", v -> v.take(3), List.of(1, 2, 3)),
                new Step("takeLast", v -> v.takeLast(2), List.of(5, 6)),
                new Step("skip", v -> v.skip(4), List.of(5, 6)),
                new Step("takeWhile", v -> v.takeWhile(x -> x < 4), List.of(1, 2, 3)),
                new Step("takeUntil", v -> v.takeUntil(x -> x == 4), List.of(1, 2, 3)),
                new Step("skipWhile", v -> v.skipWhile(x -> x < 5), List.of(5, 6)),
                new Step("skipUntil", v -> v.skipUntil(x -> x == 5), List.of(5, 6)));
    }

    private static void assertTwoPasses(PullCountingIterable<Integer> source,
            LazyEnumerable<Integer> view, List<Integer> expected) {
        assertFalse(expected.isEmpty());
        List<Integer> first = view.toList();
        List<Integer> second = view.toList();
        assertEquals(expected.size(), first.size());
        assertEquals(expected, first);
        assertEquals(expected, second);
        assertEquals(2, source.iteratorCalls());
        List<Integer> pulls = source.pullsPerPass();
        assertEquals(2, pulls.size());
        assertTrue(pulls.get(0) > 0);
        assertEquals(pulls.get(0), pulls.get(1));
    }

    @TestFactory
    Stream<DynamicTest> eachStepOverCountingSourceGivesSameItemsOnTwoPasses() {
        return steps().stream().map(step -> DynamicTest.dynamicTest(step.name(), () -> {
            PullCountingIterable<Integer> source = new PullCountingIterable<>(SIX);
            LazyEnumerable<Integer> view = step.apply().apply(LazyEnumerable.from(source));
            assertEquals(0, source.iteratorCalls());
            assertTwoPasses(source, view, step.expected());
        }));
    }

    @Test
    void fromOverCountingSourceGivesSameItemsOnTwoPasses() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(SIX);
        assertTwoPasses(source, LazyEnumerable.from(source), List.of(1, 2, 3, 4, 5, 6));
        assertEquals(List.of(6, 6), source.pullsPerPass());
    }

    @Test
    void rangeGivesSameItemsOnTwoPasses() {
        LazyEnumerable<Integer> view = LazyEnumerable.range(1, 4);
        List<Integer> expected = List.of(1, 2, 3, 4);
        assertEquals(4, expected.size());
        assertEquals(expected, view.toList());
        assertEquals(expected, view.toList());
    }

    @Test
    void timesCallsFactoryAgainOnEveryPass() {
        List<Integer> calls = new ArrayList<>();
        LazyEnumerable<Integer> view = LazyEnumerable.times(3, i -> {
            calls.add(i);
            return i * 2;
        });
        List<Integer> expected = List.of(2, 4, 6);
        assertEquals(3, expected.size());
        assertEquals(expected, view.toList());
        assertEquals(expected, view.toList());
        assertEquals(6, calls.size());
    }

    @Test
    void emptyGivesNothingOnTwoPasses() {
        LazyEnumerable<Integer> view = LazyEnumerable.empty();
        assertEquals(0, view.toList().size());
        assertEquals(0, view.toList().size());
    }

    @Test
    void listSourceChangedBetweenPassesShowsChangeOnSecondPass() {
        List<Integer> source = new ArrayList<>(List.of(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).map(x -> x * 10);
        List<Integer> before = List.of(10, 20, 30);
        List<Integer> after = List.of(10, 20, 30, 40);
        assertEquals(3, before.size());
        assertEquals(before, view.toList());
        source.add(4);
        assertEquals(4, after.size());
        assertEquals(after, view.toList());
    }

    @Test
    void arrayListChangedDuringPassFailsWithSourcesOwnException() {
        List<Integer> source = new ArrayList<>(List.of(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).map(x -> x * 10);
        Iterator<Integer> it = view.iterator();
        assertEquals(10, it.next());
        source.add(4);
        assertThrows(ConcurrentModificationException.class, () -> {
            it.hasNext();
            it.next();
        });
    }

    @Test
    void oneShotSourceFailsOnSecondPassWithSourcesOwnException() {
        OneShotSource<Integer> source = new OneShotSource<>(SIX);
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).filter(x -> x > 3);
        List<Integer> expected = List.of(4, 5, 6);
        assertEquals(3, expected.size());
        assertEquals(expected, view.toList());
        IllegalStateException failure =
                assertThrows(IllegalStateException.class, view::toList);
        assertEquals("one-shot source was already read", failure.getMessage());
    }

    @Test
    void concatOverOneShotItemsFailsOnSecondPassWithSameException() {
        OneShotSource<Integer> items = new OneShotSource<>(List.of(3, 4));
        LazyEnumerable<Integer> view = LazyEnumerable.from(List.of(1, 2)).concat(items);
        List<Integer> expected = List.of(1, 2, 3, 4);
        assertEquals(4, expected.size());
        assertEquals(expected, view.toList());
        IllegalStateException failure =
                assertThrows(IllegalStateException.class, view::toList);
        assertEquals("one-shot source was already read", failure.getMessage());
    }

    @Test
    void takeOverPagedSourceRunsNoQueryForNextItem() {
        PagedSource<Integer> source =
                new PagedSource<>(List.of(List.of(1, 2), List.of(3, 4), List.of(5, 6)));
        List<Integer> expected = List.of(1, 2);
        assertEquals(2, expected.size());
        assertEquals(expected, LazyEnumerable.from(source).take(2).toList());
        assertEquals(1, source.pageQueries());
    }

    @Test
    void takeAcrossPageBoundaryRunsOneQueryPerNeededPage() {
        PagedSource<Integer> source =
                new PagedSource<>(List.of(List.of(1, 2), List.of(3, 4), List.of(5, 6)));
        List<Integer> expected = List.of(1, 2, 3);
        assertEquals(3, expected.size());
        assertEquals(expected, LazyEnumerable.from(source).take(3).toList());
        assertEquals(2, source.pageQueries());
    }

    @Test
    void interleavedIteratorsKeepSeparateCountersAndResults() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(SIX);
        LazyEnumerable<Integer> view =
                LazyEnumerable.from(source).filter(x -> x % 2 == 0).map(x -> x * 10);
        Iterator<Integer> a = view.iterator();
        Iterator<Integer> b = view.iterator();
        assertEquals(2, source.iteratorCalls());
        List<Integer> fromA = new ArrayList<>();
        List<Integer> fromB = new ArrayList<>();
        fromA.add(a.next());
        fromA.add(a.next());
        fromB.add(b.next());
        fromA.add(a.next());
        fromB.add(b.next());
        fromB.add(b.next());
        assertFalse(a.hasNext());
        assertFalse(b.hasNext());
        List<Integer> expected = List.of(20, 40, 60);
        assertEquals(3, expected.size());
        assertEquals(expected, fromA);
        assertEquals(expected, fromB);
        assertEquals(List.of(6, 6), source.pullsPerPass());
    }
}
