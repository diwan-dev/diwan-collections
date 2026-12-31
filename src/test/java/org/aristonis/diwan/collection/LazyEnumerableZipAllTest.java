// --- about start ---
// desc: Tests the public zipAll step of a lazy view: pairing and padding, build without reads, per-side read counts, a new other iterator per pass, closing of a lazy other and of a raw closeable other, a failing other.iterator(), null arguments, take over zipAll, a one-shot source, the iterator protocol and an other that is not copied.
// outline: pairing, build, counts, passes, closing, failingOther, errorPaths, nullArguments, take, secondPass, protocol, notCopied
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.LazyFixtures.ThrowingSource;
import org.junit.jupiter.api.Test;

class LazyEnumerableZipAllTest {

    private static final BiFunction<Integer, Integer, String> PAIR = (a, b) -> a + "," + b;

    private static List<String> zipped(List<Integer> left, List<Integer> right) {
        return LazyEnumerable.from(left).zipAll(right, PAIR).toList();
    }

    // --- pairing and padding ---

    @Test
    void longerSourcePadsTheMissingOtherSideWithNull() {
        List<String> result = zipped(List.of(1, 2, 3), List.of(10, 20));

        assertEquals(List.of("1,10", "2,20", "3,null"), result);
        assertEquals(EnumerableList.of(List.of(1, 2, 3)).zipAll(List.of(10, 20), PAIR), result);
    }

    @Test
    void longerOtherPadsTheMissingSourceSideWithNull() {
        List<String> result = zipped(List.of(1), List.of(10, 20, 30));

        assertEquals(List.of("1,10", "null,20", "null,30"), result);
        assertEquals(EnumerableList.of(List.of(1)).zipAll(List.of(10, 20, 30), PAIR), result);
    }

    @Test
    void nullItemsReachTheCombinerAsTheyAre() {
        List<String> result =
                zipped(Arrays.<Integer>asList(null, 2), Arrays.<Integer>asList(5, null));

        assertEquals(List.of("null,5", "2,null"), result);
    }

    @Test
    void twoEmptySidesGiveNoItem() {
        List<String> result = zipped(List.of(), List.of());

        assertTrue(result.isEmpty());
        assertEquals(EnumerableList.of(List.<Integer>of()).zipAll(List.<Integer>of(), PAIR), result);
    }

    @Test
    void emptySourceWithANonEmptyOtherGivesOnlyPaddedPairs() {
        List<String> result = zipped(List.of(), List.of(7, 8));

        assertEquals(List.of("null,7", "null,8"), result);
    }

    // --- build and laziness ---

    @Test
    void buildReadsNothingAndOtherOpensAtTheFirstPull() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20));

        LazyEnumerable<String> view = LazyEnumerable.from(source).zipAll(other, PAIR);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, other.iteratorCalls());
        Iterator<String> pass = view.iterator();
        assertEquals(0, other.iteratorCalls());
        assertTrue(pass.hasNext());
        assertEquals(1, other.iteratorCalls());
        assertEquals("1,10", pass.next());
    }

    // --- counts per side ---

    @Test
    void shortSourceAndLongOtherAreAskedOncePerRoundAndNeverAfterTheyFinish() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> other =
                new PullCountingIterable<>(List.of(10, 20, 30, 40));

        List<String> result = LazyEnumerable.from(source).zipAll(other, PAIR).toList();

        assertEquals(List.of("1,10", "2,20", "null,30", "null,40"), result);
        assertEquals(List.of("hasNext:true", "next", "hasNext:true", "next", "hasNext:false"),
                source.callLog());
        assertEquals(3, source.explicitHasNextCalls());
        assertEquals(2, source.explicitNextCalls());
        assertEquals(List.of("hasNext:true", "next", "hasNext:true", "next", "hasNext:true",
                "next", "hasNext:true", "next", "hasNext:false"), other.callLog());
        assertEquals(5, other.explicitHasNextCalls());
        assertEquals(4, other.explicitNextCalls());
    }

    @Test
    void longSourceAndShortOtherGiveTheMirroredCounts() {
        PullCountingIterable<Integer> source =
                new PullCountingIterable<>(List.of(10, 20, 30, 40));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(1, 2));

        List<String> result = LazyEnumerable.from(source).zipAll(other, PAIR).toList();

        assertEquals(List.of("10,1", "20,2", "30,null", "40,null"), result);
        assertEquals(5, source.explicitHasNextCalls());
        assertEquals(4, source.explicitNextCalls());
        assertEquals(List.of("hasNext:true", "next", "hasNext:true", "next", "hasNext:false"),
                other.callLog());
    }

    @Test
    void takeOneOverLongSidesPullsOneItemPerSideAndRunsTheCombinerOnce() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(rangeOf(100));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(rangeOf(100));
        int[] combinerRuns = {0};

        List<String> result = LazyEnumerable.from(source).zipAll(other, (a, b) -> {
            combinerRuns[0]++;
            return PAIR.apply(a, b);
        }).take(1).toList();

        assertEquals(List.of("1,1"), result);
        assertEquals(List.of("hasNext:true", "next"), source.callLog());
        assertEquals(List.of("hasNext:true", "next"), other.callLog());
        assertEquals(1, combinerRuns[0]);
    }

    // --- passes ---

    @Test
    void reIterableOtherIsAskedForANewIteratorOnEveryPass() {
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20));
        LazyEnumerable<String> view = LazyEnumerable.from(List.of(1, 2)).zipAll(other, PAIR);

        List<String> first = view.toList();
        List<String> second = view.toList();

        assertEquals(List.of("1,10", "2,20"), first);
        assertEquals(List.of("1,10", "2,20"), second);
        assertEquals(2, other.iteratorCalls());
    }

    @Test
    void oneShotOtherFailsTheSecondPassOnItsFirstPullWithoutReplay() {
        LazyEnumerable<String> view = LazyEnumerable.from(List.of(1, 2))
                .zipAll(new OneShotSource<>(List.of(10, 20)), PAIR);

        assertEquals(List.of("1,10", "2,20"), view.toList());

        Iterator<String> second = view.iterator();
        IllegalStateException failure = assertThrows(IllegalStateException.class, second::hasNext);
        assertEquals("one-shot source was already read", failure.getMessage());
    }

    // --- closing ---

    @Test
    void takeOneEndsTheLazyOtherAndClosesBothSourcesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

        List<String> result =
                LazyEnumerable.from(source).zipAll(LazyEnumerable.from(other), PAIR).take(1).toList();

        assertEquals(List.of("1,10"), result);
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }

    @Test
    void findFirstEndsTheLazyOtherAndClosesBothSourcesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

        Optional<String> first =
                LazyEnumerable.from(source).zipAll(LazyEnumerable.from(other), PAIR).findFirst();

        assertEquals(Optional.of("1,10"), first);
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }

    @Test
    void throwingCombinerClosesBothSourcesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));
        IllegalStateException failure = new IllegalStateException("combiner");
        LazyEnumerable<String> view = LazyEnumerable.from(source)
                .<Integer, String>zipAll(LazyEnumerable.from(other), (a, b) -> {
                    throw failure;
                });

        IllegalStateException thrown = assertThrows(IllegalStateException.class, view::toList);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }

    @Test
    void shorterSourceLetsTheLazyOtherRunToItsOwnEndAndCloseOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20));

        List<String> result =
                LazyEnumerable.from(source).zipAll(LazyEnumerable.from(other), PAIR).toList();

        assertEquals(List.of("1,10", "null,20"), result);
        assertEquals(1, source.closeCount());
        assertEquals(1, other.closeCount());
    }

    @Test
    void keepOpenOtherIsNeverClosedWhileTheSourceIsClosedOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

        List<String> result = LazyEnumerable.from(source)
                .zipAll(LazyEnumerable.from(other).keepOpen(), PAIR).take(1).toList();

        assertEquals(List.of("1,10"), result);
        assertEquals(1, source.closeCount());
        assertEquals(0, other.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedWhenTheZipStopsEarly() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

        List<String> result = LazyEnumerable.from(source).zipAll(other, PAIR).take(1).toList();

        assertEquals(List.of("1,10"), result);
        assertEquals(1, source.closeCount());
        assertEquals(0, other.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedWhenTheZipReadsToItsEnd() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));

        List<String> result = LazyEnumerable.from(source).zipAll(other, PAIR).toList();

        assertEquals(List.of("1,10", "2,20", "3,30"), result);
        assertEquals(1, source.closeCount());
        assertEquals(0, other.closeCount());
    }

    @Test
    void rawCloseableOtherIsNeverClosedWhenTheCombinerThrows() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20, 30));
        LazyEnumerable<String> view =
                LazyEnumerable.from(source).<Integer, String>zipAll(other, (a, b) -> {
                    throw new IllegalStateException("combiner");
                });

        assertThrows(IllegalStateException.class, view::toList);

        assertEquals(1, source.closeCount());
        assertEquals(0, other.closeCount());
    }

    // --- failing other.iterator() ---

    @Test
    void failingOtherIteratorThrowsUnwrappedAndClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2));
        IllegalStateException failure = new IllegalStateException("other refuses");
        Iterator<String> pass =
                LazyEnumerable.from(source).zipAll(new ThrowingSource<Integer>(failure), PAIR)
                        .iterator();

        IllegalStateException thrown = assertThrows(IllegalStateException.class, pass::hasNext);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
        assertFalse(pass.hasNext());
        assertEquals(1, source.closeCount());
    }

    @Test
    void zippingAViewWithItselfOverAOneShotSourceFailsOnTheFirstPull() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(new OneShotSource<>(List.of(1, 2)));
        Iterator<String> pass = view.zipAll(view, PAIR).iterator();

        IllegalStateException thrown = assertThrows(IllegalStateException.class, pass::hasNext);

        assertEquals("one-shot source was already read", thrown.getMessage());
        assertFalse(pass.hasNext());
    }

    // --- error paths ---

    @Test
    void combinerThrowingAnAssertionErrorRethrowsTheSameObjectClosesOnceAndStops() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        AssertionError failure = new AssertionError("combiner");
        int[] combinerRuns = {0};
        Iterator<String> pass =
                LazyEnumerable.from(source).<Integer, String>zipAll(List.of(10, 20, 30), (a, b) -> {
                    combinerRuns[0]++;
                    throw failure;
                }).iterator();

        AssertionError thrown = assertThrows(AssertionError.class, pass::next);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
        assertFalse(pass.hasNext());
        assertEquals(1, combinerRuns[0]);
        assertEquals(1, source.closeCount());
    }

    @Test
    void otherIteratorThrowingAnAssertionErrorRethrowsTheSameObjectAndClosesOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2));
        AssertionError failure = new AssertionError("other refuses");
        Iterator<String> pass =
                LazyEnumerable.from(source).zipAll(new ThrowingSource<Integer>(failure), PAIR)
                        .iterator();

        AssertionError thrown = assertThrows(AssertionError.class, pass::hasNext);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
        assertFalse(pass.hasNext());
        assertEquals(1, source.closeCount());
    }

    @Test
    void sourceNextThrowingAnAssertionErrorRethrowsTheSameObjectAndRunsNoMoreCombiner() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        AssertionError failure = new AssertionError("source next");
        int[] combinerRuns = {0};
        Iterator<String> pass = LazyEnumerable.from(source).tapEach(x -> {
            if (x == 2) {
                throw failure;
            }
        }).zipAll(List.of(10, 20, 30), (a, b) -> {
            combinerRuns[0]++;
            return PAIR.apply(a, b);
        }).iterator();
        assertEquals("1,10", pass.next());

        AssertionError thrown = assertThrows(AssertionError.class, pass::next);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
        assertFalse(pass.hasNext());
        assertEquals(1, combinerRuns[0]);
    }

    // --- null arguments ---

    @Test
    void nullOtherThrowsAtBuildAndReadsNothing() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> view.zipAll(null, PAIR));

        assertTrue(thrown.getMessage().contains("other"));
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void nullCombinerThrowsAtBuildAndReadsNothing() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);
        BiFunction<Integer, Integer, String> noCombiner = null;

        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> view.zipAll(List.of(10, 20), noCombiner));

        assertTrue(thrown.getMessage().contains("combiner"));
        assertEquals(0, source.iteratorCalls());
    }

    // --- take over zipAll ---

    @Test
    void takeTwoOverAZipKeepsTheFirstTwoPairs() {
        List<String> result = LazyEnumerable.from(List.of(1, 2, 3))
                .zipAll(List.of(10, 20, 30), PAIR).take(2).toList();

        assertEquals(List.of("1,10", "2,20"), result);
    }

    // --- second pass over one-shot and closeable sources ---

    @Test
    void secondPassOverAOneShotSourceThrowsOnTheFirstPullAndReplaysNothing() {
        LazyEnumerable<String> view =
                LazyEnumerable.from(new OneShotSource<>(List.of(1, 2))).zipAll(List.of(10, 20), PAIR);

        assertEquals(List.of("1,10", "2,20"), view.toList());

        assertThrows(IllegalStateException.class, view::iterator);
        assertThrows(IllegalStateException.class, view::toList);
    }

    @Test
    void zipOverAReIterableCloseableSourceClosesOncePerPass() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2));
        LazyEnumerable<String> view = LazyEnumerable.from(source).zipAll(List.of(10, 20), PAIR);

        List<String> first = view.toList();
        List<String> second = view.eager();

        assertEquals(List.of("1,10", "2,20"), first);
        assertEquals(List.of("1,10", "2,20"), second);
        assertEquals(2, source.closeCount());
    }

    // --- iterator protocol ---

    @Test
    void hasNextTwiceThenNextPullsOnePairAndStartsNoSecondRound() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1, 2, 3));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10, 20, 30));
        Iterator<String> pass = LazyEnumerable.from(source).zipAll(other, PAIR).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        String pair = pass.next();

        assertEquals("1,10", pair);
        assertEquals(List.of("hasNext:true", "next"), source.callLog());
        assertEquals(List.of("hasNext:true", "next"), other.callLog());
    }

    @Test
    void nextWithoutHasNextGivesTheFirstPair() {
        Iterator<String> pass =
                LazyEnumerable.from(List.of(1, 2)).zipAll(List.of(10, 20), PAIR).iterator();

        assertEquals("1,10", pass.next());
        assertEquals("2,20", pass.next());
        assertFalse(pass.hasNext());
    }

    @Test
    void nextPastTheEndThrowsAndAsksNoFinishedSideAgain() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of(1));
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of(10));
        Iterator<String> pass = LazyEnumerable.from(source).zipAll(other, PAIR).iterator();
        assertEquals("1,10", pass.next());
        assertFalse(pass.hasNext());
        List<String> sourceLog = source.callLog();
        List<String> otherLog = other.callLog();
        assertEquals(List.of("hasNext:true", "next", "hasNext:false"), sourceLog);
        assertEquals(List.of("hasNext:true", "next", "hasNext:false"), otherLog);

        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(sourceLog, source.callLog());
        assertEquals(otherLog, other.callLog());
    }

    @Test
    void emptySidesAreAskedOnceAndNothingIsPulled() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of());
        PullCountingIterable<Integer> other = new PullCountingIterable<>(List.of());
        Iterator<String> pass = LazyEnumerable.from(source).zipAll(other, PAIR).iterator();

        assertFalse(pass.hasNext());
        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(List.of("hasNext:false"), source.callLog());
        assertEquals(List.of("hasNext:false"), other.callLog());
    }

    // --- other is not copied ---

    @Test
    void changeToOtherBeforeThePassStartsIsSeenByThePass() {
        List<Integer> other = new ArrayList<>(List.of(10, 20));
        LazyEnumerable<String> view = LazyEnumerable.from(List.of(1, 2)).zipAll(other, PAIR);

        other.add(30);

        assertEquals(List.of("1,10", "2,20", "null,30"), view.toList());
    }

    @Test
    void changeToOtherAfterTheFirstPullThrowsItsOwnFailFastExceptionAndClosesTheSource() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        List<Integer> other = new ArrayList<>(List.of(10, 20, 30));
        LazyEnumerable<String> view = LazyEnumerable.from(source).zipAll(other, (a, b) -> {
            other.add(40);
            return PAIR.apply(a, b);
        });

        assertThrows(ConcurrentModificationException.class, view::toList);

        assertEquals(1, source.closeCount());
    }

    private static List<Integer> rangeOf(int count) {
        List<Integer> items = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            items.add(i);
        }
        return items;
    }
}
