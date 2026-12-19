// --- about start ---
// desc: Tests the pull counts of every lazy step: what a pass asks the source for, and nothing more.
// outline: Walk, walk, buildingReadsNothing, from, eager, filter, reject, map, flatMap, tapEach, concat, skip, skipUntil, skipWhile, take, takeUntil, takeWhile, range, times, lazyEntry, nextWithoutHasNext, emptySource
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

/**
 * Pull counts of the lazy steps: filter, flatMap, map, skip, skipUntil, skipWhile, take, takeUntil,
 * takeWhile, tapEach, times and concat.
 *
 * <p>A final {@code first()} is written as {@code take(1)}. The counting source answers each element with one {@code hasNext()} of the view plus one
 * {@code hasNext()} inside its own {@code next()}, so a source call count after n pulled items is
 * {@code 2n} for {@code hasNext()} and {@code n} for {@code next()}.
 */
class LazyEnumerableLazinessTest {

    /** What a walk saw: the items, and the source call counts at two moments. */
    private record Walk(List<Integer> items, List<Integer> afterLastItem, List<Integer> afterEnd) {
    }

    private static List<Integer> oneTo(int count) {
        return IntStream.rangeClosed(1, count).boxed().toList();
    }

    private static PullCountingIterable<Integer> source(int count) {
        return new PullCountingIterable<>(oneTo(count));
    }

    /** Flat list of hasNext and next call counts, two numbers per source. */
    private static List<Integer> calls(PullCountingIterable<?>... sources) {
        List<Integer> counts = new ArrayList<>();
        for (PullCountingIterable<?> one : sources) {
            counts.add(one.hasNextCalls());
            counts.add(one.nextCalls());
        }
        return counts;
    }

    /**
     * Reads one pass item by item. Every hasNext() is asked twice and the second answer must add
     * no source call; after the end one more hasNext() must add none either.
     */
    private static Walk walk(LazyEnumerable<Integer> view, PullCountingIterable<?>... sources) {
        Iterator<Integer> it = view.iterator();
        List<Integer> items = new ArrayList<>();
        List<Integer> afterLast = calls(sources);
        while (true) {
            boolean first = it.hasNext();
            List<Integer> before = calls(sources);
            boolean second = it.hasNext();
            assertEquals(first, second);
            assertEquals(before, calls(sources), "second hasNext() must add no source call");
            if (!first) {
                break;
            }
            items.add(it.next());
            afterLast = calls(sources);
        }
        List<Integer> afterEnd = calls(sources);
        assertFalse(it.hasNext());
        assertEquals(afterEnd, calls(sources), "hasNext() after the end must add no source call");
        return new Walk(items, afterLast, afterEnd);
    }

    private static void assertItems(List<Integer> expected, Walk walk) {
        assertFalse(expected.isEmpty(), "expected items must not be empty");
        assertEquals(expected.size(), walk.items().size());
        assertEquals(expected, walk.items());
    }

    private static void assertSourceCalls(int hasNext, int next, List<Integer> actual) {
        assertEquals(List.of(hasNext, next), actual);
    }

    @Test
    void buildingEveryStepReadsZeroFromTheSource() {
        List<Function<LazyEnumerable<Integer>, LazyEnumerable<?>>> steps = List.of(
                v -> v.filter(x -> x > 5), v -> v.reject(x -> x > 5), v -> v.map(x -> x + 1),
                v -> v.flatMap(x -> List.of(x)), v -> v.tapEach(x -> { }),
                v -> v.concat(List.of(1)), v -> v.take(10), v -> v.skip(10),
                v -> v.takeWhile(x -> x < 10), v -> v.takeUntil(x -> x == 10),
                v -> v.skipWhile(x -> x < 10), v -> v.skipUntil(x -> x == 10));
        assertEquals(12, steps.size());
        for (Function<LazyEnumerable<Integer>, LazyEnumerable<?>> step : steps) {
            PullCountingIterable<Integer> source = source(20);

            step.apply(LazyEnumerable.from(source));

            assertEquals(0, source.iteratorCalls());
            assertEquals(0, source.hasNextCalls());
            assertEquals(0, source.nextCalls());
        }
    }

    @Test
    void fromReadsEachItemOnceInOnePass() {
        PullCountingIterable<Integer> source = source(5);

        Walk walk = walk(LazyEnumerable.from(source), source);

        assertItems(List.of(1, 2, 3, 4, 5), walk);
        assertEquals(1, source.iteratorCalls());
        assertEquals(List.of(5), source.pullsPerPass());
        assertSourceCalls(10, 5, walk.afterLastItem());
        assertSourceCalls(11, 5, walk.afterEnd());
    }

    @Test
    void eagerReadsTheSourceOnce() {
        PullCountingIterable<Integer> source = source(5);

        EnumerableList<Integer> list = LazyEnumerable.from(source).eager();

        assertEquals(List.of(1, 2, 3, 4, 5), list);
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
        assertEquals(11, source.hasNextCalls());
    }

    @Test
    void filterReadsEachItemOnce() {
        PullCountingIterable<Integer> source = source(10);

        Walk walk = walk(LazyEnumerable.from(source).filter(x -> x > 5), source);

        assertItems(List.of(6, 7, 8, 9, 10), walk);
        assertEquals(1, source.iteratorCalls());
        assertSourceCalls(20, 10, walk.afterLastItem());
        assertSourceCalls(21, 10, walk.afterEnd());
    }

    @Test
    void rejectReadsEachItemOnce() {
        PullCountingIterable<Integer> source = source(10);

        Walk walk = walk(LazyEnumerable.from(source).reject(x -> x > 5), source);

        assertItems(List.of(1, 2, 3, 4, 5), walk);
        assertEquals(1, source.iteratorCalls());
        assertSourceCalls(10, 5, walk.afterLastItem());
        assertSourceCalls(21, 10, walk.afterEnd());
    }

    @Test
    void mapTakeTwoPullsTwo() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).map(x -> x + 1).take(2), source);

        assertItems(List.of(2, 3), walk);
        assertSourceCalls(4, 2, walk.afterLastItem());
        assertSourceCalls(4, 2, walk.afterEnd());
    }

    @Test
    void flatMapTakeFivePullsThreeSourceItems() {
        PullCountingIterable<Integer> source = source(5);

        Walk walk = walk(LazyEnumerable.from(source)
                .flatMap(v -> LazyEnumerable.range(1, v).toList()).take(5), source);

        assertItems(List.of(1, 1, 2, 1, 2), walk);
        assertSourceCalls(6, 3, walk.afterLastItem());
        assertSourceCalls(6, 3, walk.afterEnd());
    }

    @Test
    void tapEachIsEmptyBeforeThePullAndHoldsOneToFiveAfter() {
        PullCountingIterable<Integer> source = source(20);
        List<Integer> tapped = new ArrayList<>();
        LazyEnumerable<Integer> view = LazyEnumerable.from(source).tapEach(tapped::add).take(5);

        assertTrue(tapped.isEmpty());
        Walk walk = walk(view, source);

        assertItems(List.of(1, 2, 3, 4, 5), walk);
        assertEquals(List.of(1, 2, 3, 4, 5), tapped);
        assertSourceCalls(10, 5, walk.afterEnd());
    }

    @Test
    void tapEachRunsOncePerItemOnAFullRead() {
        PullCountingIterable<Integer> source = source(5);
        List<Integer> tapped = new ArrayList<>();

        Walk walk = walk(LazyEnumerable.from(source).tapEach(tapped::add), source);

        assertItems(List.of(1, 2, 3, 4, 5), walk);
        assertEquals(List.of(1, 2, 3, 4, 5), tapped);
        assertEquals(1, source.iteratorCalls());
        assertSourceCalls(10, 5, walk.afterLastItem());
        assertSourceCalls(11, 5, walk.afterEnd());
    }

    @Test
    void concatTakeTwoReadsSecondZeroTimes() {
        PullCountingIterable<Integer> first = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> second = new PullCountingIterable<>(List.of(10, 20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(first).concat(second).take(2);

        assertEquals(0, first.iteratorCalls());
        assertEquals(0, second.iteratorCalls());
        Walk walk = walk(view, first, second);

        assertItems(List.of(1, 2), walk);
        assertEquals(1, first.iteratorCalls());
        assertEquals(0, second.iteratorCalls());
        assertEquals(List.of(4, 2, 0, 0), walk.afterEnd());
    }

    @Test
    void concatTakeThreePullsTwoThenOne() {
        PullCountingIterable<Integer> first = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> second = new PullCountingIterable<>(List.of(10, 20));

        Walk walk = walk(LazyEnumerable.from(first).concat(second).take(3), first, second);

        assertItems(List.of(1, 2, 10), walk);
        assertEquals(1, first.iteratorCalls());
        assertEquals(1, second.iteratorCalls());
        assertEquals(List.of(5, 2, 2, 1), walk.afterLastItem());
        assertEquals(List.of(5, 2, 2, 1), walk.afterEnd());
    }

    @Test
    void skipTenThenTakeTwoPullsTwelve() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).skip(10).take(2), source);

        assertItems(List.of(11, 12), walk);
        assertSourceCalls(24, 12, walk.afterLastItem());
        assertSourceCalls(24, 12, walk.afterEnd());
    }

    @Test
    void skipUntilAcceptedTenTakeOnePullsTen() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).skipUntil(x -> x == 10).take(1), source);

        assertItems(List.of(10), walk);
        assertSourceCalls(20, 10, walk.afterLastItem());
        assertSourceCalls(20, 10, walk.afterEnd());
    }

    @Test
    void skipUntilNeverAcceptedYieldsNothingAfterReadingAll() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).skipUntil(x -> x == 99).take(1), source);

        assertTrue(walk.items().isEmpty());
        assertSourceCalls(41, 20, walk.afterEnd());
    }

    @Test
    void skipWhileOnePullsTwoForTheFirstKeptItem() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).skipWhile(x -> x == 1).take(1), source);

        assertItems(List.of(2), walk);
        assertSourceCalls(4, 2, walk.afterLastItem());
        assertSourceCalls(4, 2, walk.afterEnd());
    }

    @Test
    void skipWhileBelowTenPullsTen() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).skipWhile(x -> x < 10).take(1), source);

        assertItems(List.of(10), walk);
        assertSourceCalls(20, 10, walk.afterLastItem());
        assertSourceCalls(20, 10, walk.afterEnd());
    }

    @Test
    void takeTenPullsTenAndAsksNoEleventh() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).take(10), source);

        assertItems(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), walk);
        assertSourceCalls(20, 10, walk.afterLastItem());
        assertSourceCalls(20, 10, walk.afterEnd());
    }

    @Test
    void takeTenOverFourItemsYieldsFourAndAsksOneEnd() {
        PullCountingIterable<Integer> source = source(4);

        Walk walk = walk(LazyEnumerable.from(source).take(10), source);

        assertItems(List.of(1, 2, 3, 4), walk);
        assertSourceCalls(8, 4, walk.afterLastItem());
        assertSourceCalls(9, 4, walk.afterEnd());
    }

    @Test
    void takeWhileBelowTenPullsTenAndYieldsNine() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).takeWhile(x -> x < 10), source);

        assertItems(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9), walk);
        assertSourceCalls(18, 9, walk.afterLastItem());
        assertSourceCalls(20, 10, walk.afterEnd());
    }

    @Test
    void takeWhileRefusingTheFirstItemYieldsNothingAfterOnePull() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).takeWhile(x -> x == 0), source);

        assertTrue(walk.items().isEmpty());
        assertSourceCalls(2, 1, walk.afterEnd());
    }

    @Test
    void takeUntilTenPullsTenAndYieldsNine() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).takeUntil(x -> x == 10), source);

        assertItems(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9), walk);
        assertSourceCalls(18, 9, walk.afterLastItem());
        assertSourceCalls(20, 10, walk.afterEnd());
    }

    @Test
    void takeUntilNeverAcceptedYieldsAllTwenty() {
        PullCountingIterable<Integer> source = source(20);

        Walk walk = walk(LazyEnumerable.from(source).takeUntil(x -> x == 99), source);

        assertItems(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20),
                walk);
        assertSourceCalls(40, 20, walk.afterLastItem());
        assertSourceCalls(41, 20, walk.afterEnd());
    }

    @Test
    void rangeTakeFiftyRunsZeroTapsWhenBuiltAndTakeFivePullsFive() {
        List<Integer> pulled = new ArrayList<>();
        LazyEnumerable.range(1, Integer.MAX_VALUE).tapEach(pulled::add).take(50);

        assertTrue(pulled.isEmpty());

        List<Integer> five = LazyEnumerable.range(1, Integer.MAX_VALUE).tapEach(pulled::add)
                .take(5).toList();

        assertEquals(List.of(1, 2, 3, 4, 5), five);
        assertEquals(List.of(1, 2, 3, 4, 5), pulled);
    }

    @Test
    void timesWithMaxCountTakeTwoCallsTheFactoryTwice() {
        List<Integer> made = new ArrayList<>();

        List<Integer> items = LazyEnumerable.times(Integer.MAX_VALUE, i -> {
            made.add(i);
            return i;
        }).take(2).toList();

        assertEquals(List.of(1, 2), items);
        assertEquals(List.of(1, 2), made);
    }

    @Test
    void lazyOnAnEnumerableReadsOnlyWhatTheStepsNeed() {
        PullCountingIterable<Integer> source = source(20);
        Enumerable<Integer> enumerable = source::iterator;

        Walk walk = walk(enumerable.lazy().take(2), source);

        assertItems(List.of(1, 2), walk);
        assertEquals(1, source.iteratorCalls());
        assertSourceCalls(4, 2, walk.afterEnd());
    }

    @Test
    void lazyOnAnEnumerableListFiltersWithoutChangingTheList() {
        EnumerableList<Integer> list = EnumerableList.of(List.of(1, 2, 3));

        List<Integer> items = list.lazy().filter(x -> x > 1).toList();

        assertEquals(List.of(2, 3), items);
        assertEquals(List.of(1, 2, 3), list);
    }

    @Test
    void nextWithoutHasNextReturnsTheSameItemAsWithIt() {
        List<Function<LazyEnumerable<Integer>, LazyEnumerable<Integer>>> steps = List.of(
                v -> v.take(3), v -> v.skip(2), v -> v.skipWhile(x -> x < 4),
                v -> v.skipUntil(x -> x == 5), v -> v.takeWhile(x -> x < 10),
                v -> v.takeUntil(x -> x == 10), v -> v.map(x -> x * 2),
                v -> v.filter(x -> x > 6), v -> v.flatMap(x -> List.of(x)),
                v -> v.concat(List.of(100)), v -> v.tapEach(x -> { }));
        List<Integer> expectedFirst = List.of(1, 3, 4, 5, 1, 1, 2, 7, 1, 1, 1);
        assertEquals(11, steps.size());
        assertEquals(steps.size(), expectedFirst.size());
        for (int i = 0; i < steps.size(); i++) {
            Function<LazyEnumerable<Integer>, LazyEnumerable<Integer>> step = steps.get(i);
            PullCountingIterable<Integer> bareSource = source(20);
            PullCountingIterable<Integer> askedSource = source(20);
            Iterator<Integer> bare = step.apply(LazyEnumerable.from(bareSource)).iterator();
            Iterator<Integer> asked = step.apply(LazyEnumerable.from(askedSource)).iterator();

            assertTrue(asked.hasNext());

            assertEquals(expectedFirst.get(i), bare.next());
            assertEquals(expectedFirst.get(i), asked.next());
            assertEquals(askedSource.nextCalls(), bareSource.nextCalls(),
                    "step " + i + ": source next() calls");
        }
    }

    @Test
    void anEmptySourceSeesOneHasNextAndNoNextForEveryStepWalkedToTheEnd() {
        List<Function<LazyEnumerable<Integer>, LazyEnumerable<Integer>>> steps = List.of(
                v -> v, v -> v.filter(x -> true), v -> v.map(x -> x), v -> v.take(3),
                v -> v.skip(1), v -> v.takeWhile(x -> true), v -> v.takeUntil(x -> false),
                v -> v.skipWhile(x -> true), v -> v.skipUntil(x -> false),
                v -> v.concat(List.of()));
        assertEquals(10, steps.size());
        for (int i = 0; i < steps.size(); i++) {
            PullCountingIterable<Integer> empty = new PullCountingIterable<>(List.of());
            Iterator<Integer> it = steps.get(i).apply(LazyEnumerable.from(empty)).iterator();

            assertFalse(it.hasNext());
            assertFalse(it.hasNext());

            assertEquals(1, empty.hasNextCalls(), "step " + i + ": source hasNext() calls");
            assertEquals(0, empty.nextCalls(), "step " + i + ": source next() calls");
        }
    }
}
