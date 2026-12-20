// --- about start ---
// desc: Tests the lazy containsWhere, every and search terminals: exact pull counts, null and falsy elements, positions in the view, null callbacks, early close and a second call.
// outline: containsWhere, every, search, nullCallbacks, closing, secondCall
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableMatchTest {

    private static List<Integer> upTo(int last) {
        return IntStream.rangeClosed(1, last).boxed().collect(Collectors.toList());
    }

    private static boolean isEven(Integer value) {
        return value % 2 == 0;
    }

    private static void assertNullTest(NullPointerException error, PullCountingIterable<?> src) {
        assertEquals("test", error.getMessage());
        assertEquals(0, src.iteratorCalls());
    }

    // --- containsWhere ---

    @Test
    void containsWhereStopsAtTheFirstMatch() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(10));

        boolean found = LazyEnumerable.from(source).containsWhere(x -> x == 5);

        assertTrue(found);
        assertEquals(5, source.nextCalls());
    }

    @Test
    void containsWhereWithNoMatchReadsEverything() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(10));

        boolean found = LazyEnumerable.from(source).containsWhere(x -> x == 99);

        assertFalse(found);
        assertEquals(10, source.nextCalls());
    }

    @Test
    void containsWhereOfAnEmptyViewIsFalse() {
        assertFalse(LazyEnumerable.from(new ArrayList<Integer>()).containsWhere(x -> true));
    }

    @Test
    void containsWhereCountsAMatchingNull() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(asList((Integer) null));

        assertTrue(view.containsWhere(x -> x == null));
    }

    @Test
    void containsWhereMatchesFalsyElements() {
        assertTrue(LazyEnumerable.from(asList(1, 0)).containsWhere(x -> x == 0));
        assertTrue(LazyEnumerable.from(asList("a", "")).containsWhere(String::isEmpty));
        assertTrue(LazyEnumerable.from(asList(true, false)).containsWhere(x -> !x));
    }

    @Test
    void containsWhereOverAnEndlessViewStopsAtTheMatch() {
        AtomicInteger pulls = new AtomicInteger();
        LazyEnumerable<Integer> endless =
                LazyEnumerable.times(Integer.MAX_VALUE, i -> {
                    pulls.incrementAndGet();
                    return i;
                });

        assertTrue(endless.containsWhere(x -> x == 3));
        assertEquals(3, pulls.get());
    }

    // --- every ---

    @Test
    void everyStopsAtTheFirstRefusal() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(asList(2, 4, 5, 6));

        boolean all = LazyEnumerable.from(source).every(LazyEnumerableMatchTest::isEven);

        assertFalse(all);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void everyWithNoRefusalReadsEverything() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(asList(2, 4));

        boolean all = LazyEnumerable.from(source).every(LazyEnumerableMatchTest::isEven);

        assertTrue(all);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void everyOfAnEmptyViewIsTrue() {
        assertTrue(LazyEnumerable.from(new ArrayList<Integer>()).every(x -> false));
    }

    @Test
    void everyOverAnEndlessViewStopsAtTheRefusal() {
        AtomicInteger pulls = new AtomicInteger();
        LazyEnumerable<Integer> endless =
                LazyEnumerable.times(Integer.MAX_VALUE, i -> {
                    pulls.incrementAndGet();
                    return i;
                });

        assertFalse(endless.every(x -> x < 3));
        assertEquals(3, pulls.get());
    }

    @Test
    void everyCountsARefusedNull() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(asList(1, null));

        assertFalse(view.every(x -> x != null));
    }

    @Test
    void everyAcceptsFalsyElements() {
        assertTrue(LazyEnumerable.from(asList(0, 0)).every(x -> x == 0));
        assertTrue(LazyEnumerable.from(asList("", "")).every(String::isEmpty));
        assertTrue(LazyEnumerable.from(asList(false, false)).every(x -> !x));
    }

    // --- search ---

    @Test
    void searchGivesThePositionOfTheFirstMatch() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(asList(4, 5, 6));

        OptionalLong position = LazyEnumerable.from(source).search(x -> x == 5);

        assertTrue(position.isPresent());
        assertEquals(1L, position.getAsLong());
        assertEquals(2, source.nextCalls());
    }

    @Test
    void searchAtPositionZeroIsPresent() {
        OptionalLong position = LazyEnumerable.from(asList(4, 5, 6)).search(x -> x == 4);

        assertTrue(position.isPresent());
        assertEquals(0L, position.getAsLong());
    }

    @Test
    void searchWithNoMatchIsEmptyAfterAFullRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(asList(4, 5, 6));

        OptionalLong position = LazyEnumerable.from(source).search(x -> x == 9);

        assertFalse(position.isPresent());
        assertEquals(-1L, position.orElse(-1L));
        assertEquals(3, source.nextCalls());
    }

    @Test
    void searchCountsPositionsInTheViewAfterAnEarlierStep() {
        OptionalLong position =
                LazyEnumerable.from(asList(1, 2, 3, 4))
                        .filter(LazyEnumerableMatchTest::isEven)
                        .search(x -> x == 4);

        assertEquals(1L, position.getAsLong());
    }

    @Test
    void searchOverTimesUsesTheOneBasedValues() {
        AtomicInteger pulls = new AtomicInteger();
        LazyEnumerable<Integer> view =
                LazyEnumerable.times(100, i -> {
                    pulls.incrementAndGet();
                    return i;
                });

        OptionalLong position = view.search(x -> x == 5);

        assertEquals(4L, position.getAsLong());
        assertEquals(5, pulls.get());
    }

    @Test
    void searchFindsANullAtPositionZero() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(asList(null, 1));

        assertEquals(0L, view.search(x -> x == null).getAsLong());
    }

    @Test
    void searchPresentResultEqualsTheEagerPosition() {
        List<Integer> items = asList(4, 5, 6);
        Predicate<Integer> five = x -> x == 5;

        long lazy = LazyEnumerable.from(items).search(five).getAsLong();

        assertEquals(EnumerableList.of(items).search(five), (int) lazy);
    }

    // --- null callbacks ---

    @Test
    void containsWhereWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).containsWhere(null));

        assertNullTest(error, source);
    }

    @Test
    void everyWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).every(null));

        assertNullTest(error, source);
    }

    @Test
    void searchWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).search(null));

        assertNullTest(error, source);
    }

    @Test
    void findFirstWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).findFirst((Predicate<Integer>) null));

        assertNullTest(error, source);
    }

    @Test
    void firstOrFailWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).firstOrFail((Predicate<Integer>) null));

        assertNullTest(error, source);
    }

    @Test
    void soleWithANullTestThrowsBeforeReading() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(upTo(3));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).sole((Predicate<Integer>) null));

        assertNullTest(error, source);
    }

    // --- closing ---

    @Test
    void anEarlyStopClosesTheSourceOnceForEachTerminal() {
        List<Consumer<LazyEnumerable<Integer>>> stops = asList(
                view -> view.findFirst(x -> x == 3),
                view -> view.firstOrFail(x -> x == 3),
                view -> view.containsWhere(x -> x == 3),
                view -> view.every(x -> x < 3),
                view -> view.search(x -> x == 3));

        for (int index = 0; index < stops.size(); index++) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

            stops.get(index).accept(LazyEnumerable.from(source));

            assertEquals(1, source.closeCount(), "terminal " + index);
        }
    }

    @Test
    void soleWithATestClosesTheSourceOnceWhenASecondMatchStopsIt() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        assertThrows(DiwanCollectionsException.class,
                () -> LazyEnumerable.from(source).sole(x -> x > 0));

        assertEquals(1, source.closeCount());
    }

    // --- second call ---

    @Test
    void aSecondCallOverAOneShotSourceThrowsTheSourcesExceptionOnTheFirstPull() {
        LazyEnumerable<Integer> containsView =
                LazyEnumerable.from(new OneShotSource<>(upTo(3)));
        LazyEnumerable<Integer> everyView = LazyEnumerable.from(new OneShotSource<>(upTo(3)));
        LazyEnumerable<Integer> searchView = LazyEnumerable.from(new OneShotSource<>(upTo(3)));

        assertTrue(containsView.containsWhere(x -> x == 2));
        assertTrue(everyView.every(x -> x > 0));
        assertTrue(searchView.search(x -> x == 2).isPresent());

        assertThrows(IllegalStateException.class, () -> containsView.containsWhere(x -> x == 2));
        assertThrows(IllegalStateException.class, () -> everyView.every(x -> x > 0));
        assertThrows(IllegalStateException.class, () -> searchView.search(x -> x == 2));
    }

    @Test
    void twoCallsOverAReIterableCloseableSourceCloseTwiceInTotal() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertTrue(view.containsWhere(x -> x == 3));
        assertEquals(1, source.closeCount());
        assertEquals(2L, view.search(x -> x == 3).getAsLong());

        assertEquals(2, source.closeCount());
    }
}
