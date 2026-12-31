// --- about start ---
// desc: Tests the lazy chunkWhile(test) step: runs, test calls, the live read-only view of the open run, one look-ahead and exact read counts, null test, the iterator protocol, a failing test or source, closing, re-iteration and read-only independent runs.
// outline: runs, emptyAndSingle, lastSingleRun, liveView, readCounts, nullTest, iteratorProtocol, failures, closing, reIterate, readOnlyAndIndependent
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.BiPredicate;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableChunkWhileTest {

    private static final BiPredicate<String, List<String>> SAME_AS_LAST =
            (element, run) -> element.equals(run.get(run.size() - 1));

    private static List<String> sevenLetters() {
        return asList("A", "A", "B", "B", "C", "C", "C");
    }

    private static void assertPassFinished(Iterator<?> pass) {
        assertFalse(pass.hasNext());
        assertThrows(NoSuchElementException.class, pass::next);
    }

    @Test
    void chunkWhileGroupsConsecutiveEqualElementsAndNeverTestsTheFirstElement() {
        List<Integer> sizesSeen = new ArrayList<>();
        BiPredicate<String, List<String>> recording = (element, run) -> {
            sizesSeen.add(run.size());
            return SAME_AS_LAST.test(element, run);
        };

        List<EnumerableList<String>> runs =
                LazyEnumerable.from(sevenLetters()).chunkWhile(recording).toList();

        assertEquals(3, runs.size());
        assertEquals(asList("A", "A"), runs.get(0));
        assertEquals(asList("B", "B"), runs.get(1));
        assertEquals(asList("C", "C", "C"), runs.get(2));
        assertEquals(asList(1, 2, 1, 2, 1, 2), sizesSeen);
    }

    @Test
    void chunkWhileEqualsTheEagerChunkWhileOfTheSameInput() {
        EnumerableList<EnumerableList<String>> lazy =
                LazyEnumerable.from(sevenLetters()).chunkWhile(SAME_AS_LAST).eager();
        EnumerableList<EnumerableList<String>> eager =
                EnumerableList.of(sevenLetters()).chunkWhile(SAME_AS_LAST);

        assertEquals(3, lazy.size());
        assertEquals(eager, lazy);
    }

    @Test
    void chunkWhileOfAnEmptySourceGivesNoRunAndNeverCallsTheTest() {
        List<String> calls = new ArrayList<>();
        LazyEnumerable<EnumerableList<String>> runs = LazyEnumerable.from(new ArrayList<String>())
                .chunkWhile((element, run) -> calls.add(element));

        assertEquals(0, runs.toList().size());
        assertTrue(runs.isEmpty());
        assertEquals(0, calls.size());
    }

    @Test
    void chunkWhileOfOneElementGivesOneRunAndNeverCallsTheTest() {
        List<String> calls = new ArrayList<>();

        List<EnumerableList<String>> runs = LazyEnumerable.from(asList("A"))
                .chunkWhile((element, run) -> calls.add(element)).toList();

        assertEquals(1, runs.size());
        assertEquals(asList("A"), runs.get(0));
        assertEquals(0, calls.size());
    }

    @Test
    void aLastOneElementRunAfterACarryIsGiven() {
        List<EnumerableList<String>> runs = LazyEnumerable.from(asList("A", "A", "B"))
                .chunkWhile(SAME_AS_LAST).toList();

        assertEquals(2, runs.size());
        assertEquals(asList("A", "A"), runs.get(0));
        assertEquals(asList("B"), runs.get(1));
    }

    @Test
    void theTestReceivesTheSameLiveReadOnlyViewDuringOneRun() {
        List<List<String>> views = new ArrayList<>();
        List<List<String>> contentAtCall = new ArrayList<>();
        List<String> firstViewAtSecondCall = new ArrayList<>();
        int[] probes = {0};
        BiPredicate<String, List<String>> test = (element, run) -> {
            views.add(run);
            contentAtCall.add(new ArrayList<>(run));
            if (views.size() == 2) {
                firstViewAtSecondCall.addAll(views.get(0));
            }
            assertThrows(UnsupportedOperationException.class, () -> run.add("X"));
            assertThrows(UnsupportedOperationException.class, () -> run.set(0, "X"));
            if (run.size() >= 2) {
                assertEquals(asList("A", "A"), run.subList(0, 2));
                LazyFixtures.assertReadOnly(run);
                probes[0]++;
            }
            return SAME_AS_LAST.test(element, run);
        };

        List<EnumerableList<String>> runs =
                LazyEnumerable.from(asList("A", "A", "A", "B")).chunkWhile(test).toList();

        assertEquals(2, runs.size());
        assertEquals(asList("A", "A", "A"), runs.get(0));
        assertEquals(asList("B"), runs.get(1));
        assertEquals(3, views.size());
        assertSame(views.get(0), views.get(1));
        assertSame(views.get(1), views.get(2));
        assertEquals(asList(asList("A"), asList("A", "A"), asList("A", "A", "A")), contentAtCall);
        assertEquals(asList("A", "A"), firstViewAtSecondCall);
        assertEquals(asList("A", "A", "A"), views.get(0));
        assertEquals(2, probes[0]);
    }

    @Test
    void aNewRunGetsADifferentViewThanTheClosedRun() {
        List<List<String>> views = new ArrayList<>();
        BiPredicate<String, List<String>> test = (element, run) -> {
            views.add(run);
            return SAME_AS_LAST.test(element, run);
        };

        List<EnumerableList<String>> runs =
                LazyEnumerable.from(asList("A", "B", "B")).chunkWhile(test).toList();

        assertEquals(2, runs.size());
        assertEquals(2, views.size());
        assertNotSame(views.get(0), views.get(1));
        assertEquals(asList("A"), views.get(0));
        assertEquals(asList("B", "B"), views.get(1));
    }

    @Test
    void buildingChunkWhileReadsNothing() {
        PullCountingIterable<String> source = new PullCountingIterable<>(sevenLetters());

        LazyEnumerable<EnumerableList<String>> runs =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST);

        assertFalse(runs == null);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void findFirstPullsThreeItems() {
        PullCountingIterable<String> source = new PullCountingIterable<>(sevenLetters());

        Optional<EnumerableList<String>> first =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).findFirst();

        assertTrue(first.isPresent());
        assertEquals(asList("A", "A"), first.get());
        assertEquals(3, source.nextCalls());
    }

    @Test
    void readingToTheEndPullsSevenItemsEachOnce() {
        PullCountingIterable<String> source = new PullCountingIterable<>(sevenLetters());

        List<EnumerableList<String>> runs =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).toList();

        assertEquals(3, runs.size());
        assertEquals(asList("C", "C", "C"), runs.get(2));
        assertEquals(7, source.nextCalls());
        assertEquals(asList(7), source.pullsPerPass());
    }

    @Test
    void aNullTestThrowsNamingTestAtBuildWithoutReading() {
        PullCountingIterable<String> source = new PullCountingIterable<>(sevenLetters());
        LazyEnumerable<String> view = LazyEnumerable.from(source);

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> view.chunkWhile(null));

        assertTrue(error.getMessage().contains("test"));
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void hasNextTwiceThenNextPullsOneRun() {
        PullCountingIterable<String> source =
                new PullCountingIterable<>(asList("A", "A", "B", "B", "C"));
        Iterator<EnumerableList<String>> pass =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        EnumerableList<String> run = pass.next();

        assertEquals(asList("A", "A"), run);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void nextWithoutHasNextGivesTheRun() {
        PullCountingIterable<String> source =
                new PullCountingIterable<>(asList("A", "A", "B", "B", "C"));
        Iterator<EnumerableList<String>> pass =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).iterator();

        EnumerableList<String> run = pass.next();

        assertEquals(asList("A", "A"), run);
        assertEquals(3, source.nextCalls());
    }

    @Test
    void nextPastTheEndAfterTheCarryThrowsAndAsksTheSourceNoMore() {
        PullCountingIterable<String> source =
                new PullCountingIterable<>(asList("A", "A", "B"));
        Iterator<EnumerableList<String>> pass =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).iterator();
        assertEquals(asList("A", "A"), pass.next());
        assertEquals(asList("B"), pass.next());
        int hasNextBefore = source.hasNextCalls();
        int nextBefore = source.nextCalls();
        assertEquals(3, nextBefore);

        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(hasNextBefore, source.hasNextCalls());
        assertEquals(nextBefore, source.nextCalls());
    }

    @Test
    void anEmptySourceIsCheckedOnceByHasNext() {
        PullCountingIterable<String> source = new PullCountingIterable<>(new ArrayList<>());
        Iterator<EnumerableList<String>> pass =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).iterator();

        assertFalse(pass.hasNext());

        assertEquals(1, source.explicitHasNextCalls());
        assertEquals(0, source.explicitNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void aThrowingTestIsRethrownAsTheSameObjectClosesOnceAndEmitsNoPartialRun() {
        IllegalStateException failure = new IllegalStateException("test failed");
        CloseCountingSource<String> source =
                new CloseCountingSource<>(asList("A", "A", "A", "B"));
        List<EnumerableList<String>> emitted = new ArrayList<>();
        int[] calls = {0};
        Iterator<EnumerableList<String>> pass = LazyEnumerable.from(source)
                .chunkWhile((element, run) -> {
                    if (++calls[0] == 2) {
                        throw failure;
                    }
                    return true;
                })
                .tapEach(emitted::add).iterator();

        IllegalStateException thrown = assertThrows(IllegalStateException.class, pass::hasNext);

        assertSame(failure, thrown);
        assertEquals(2, calls[0]);
        assertEquals(0, emitted.size());
        assertEquals(1, source.closeCount());
        assertPassFinished(pass);
    }

    @Test
    void anAssertionErrorFromTheSourceMidRunIsRethrownAsTheSameObjectAndClosesOnce() {
        AssertionError failure = new AssertionError("source failed");
        CloseCountingSource<String> source =
                new CloseCountingSource<>(asList("A", "A", "A", "B"));
        List<EnumerableList<String>> emitted = new ArrayList<>();
        int[] pulls = {0};
        Iterator<EnumerableList<String>> pass = LazyEnumerable.from(source)
                .tapEach(x -> {
                    if (++pulls[0] == 3) {
                        throw failure;
                    }
                })
                .chunkWhile(SAME_AS_LAST)
                .tapEach(emitted::add).iterator();

        AssertionError thrown = assertThrows(AssertionError.class, pass::hasNext);

        assertSame(failure, thrown);
        assertEquals(3, pulls[0]);
        assertEquals(0, emitted.size());
        assertEquals(1, source.closeCount());
        assertPassFinished(pass);
    }

    @Test
    void aSourceFailingInHasNextMidRunEmitsNoPartialRun() {
        AssertionError failure = new AssertionError("hasNext failed");
        FailingPassSource<String> source =
                FailingPassSource.failingInHasNext(asList("A", "A", "A", "B"), 2, failure);
        List<EnumerableList<String>> emitted = new ArrayList<>();

        AssertionError thrown = assertThrows(AssertionError.class, () -> LazyEnumerable
                .from(source).chunkWhile(SAME_AS_LAST).tapEach(emitted::add).toList());

        assertSame(failure, thrown);
        assertEquals(0, emitted.size());
    }

    @Test
    void takeKClosesOnceAtTheKthRun() {
        CloseCountingSource<String> source = new CloseCountingSource<>(sevenLetters());
        List<Integer> closesSeen = new ArrayList<>();

        List<EnumerableList<String>> runs = LazyEnumerable.from(source)
                .chunkWhile(SAME_AS_LAST).take(2)
                .tapEach(run -> closesSeen.add(source.closeCount())).toList();

        assertEquals(2, runs.size());
        assertEquals(asList("B", "B"), runs.get(1));
        assertEquals(asList(0, 1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstClosesOnce() {
        CloseCountingSource<String> source = new CloseCountingSource<>(sevenLetters());

        Optional<EnumerableList<String>> first =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).findFirst();

        assertTrue(first.isPresent());
        assertEquals(asList("A", "A"), first.get());
        assertEquals(1, source.closeCount());
    }

    @Test
    void anEmptySourceClosesOnceAtTheEnd() {
        CloseCountingSource<String> source = new CloseCountingSource<>(new ArrayList<>());

        List<EnumerableList<String>> runs =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST).toList();

        assertEquals(0, runs.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void readingToTheEndClosesOncePerPass() {
        CloseCountingSource<String> source = new CloseCountingSource<>(sevenLetters());
        LazyEnumerable<EnumerableList<String>> runs =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST);

        assertEquals(3, runs.toList().size());
        assertEquals(1, source.closeCount());
        assertEquals(3, runs.count());
        assertEquals(2, source.closeCount());
    }

    @Test
    void readingTwiceCallsIteratorTwiceAndGivesTheSameRuns() {
        PullCountingIterable<String> source = new PullCountingIterable<>(sevenLetters());
        LazyEnumerable<EnumerableList<String>> runs =
                LazyEnumerable.from(source).chunkWhile(SAME_AS_LAST);

        List<EnumerableList<String>> first = runs.toList();
        List<EnumerableList<String>> second = runs.toList();

        assertEquals(3, first.size());
        assertEquals(asList("C", "C", "C"), first.get(2));
        assertEquals(first, second);
        assertEquals(2, source.iteratorCalls());
    }

    @Test
    void everyRunIsReadOnlyAndKeepsItsContentWhenLaterRunsAreRead() {
        Iterator<EnumerableList<String>> pass =
                LazyEnumerable.from(sevenLetters()).chunkWhile(SAME_AS_LAST).iterator();
        EnumerableList<String> first = pass.next();
        assertEquals(asList("A", "A"), first);

        EnumerableList<String> second = pass.next();
        EnumerableList<String> third = pass.next();

        assertEquals(asList("A", "A"), first);
        assertEquals(asList("B", "B"), second);
        assertEquals(asList("C", "C", "C"), third);
        assertNotSame(first, second);
        assertNotSame(second, third);
        assertFalse(pass.hasNext());
        LazyFixtures.assertReadOnly(first);
        LazyFixtures.assertReadOnly(second);
        LazyFixtures.assertReadOnly(third);
    }
}
