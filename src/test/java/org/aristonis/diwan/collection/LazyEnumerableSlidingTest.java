// --- about start ---
// desc: Tests the lazy sliding step: literal windows, build errors, pull counts, long counters, copied read-only windows, the iterator protocol, close and second passes.
// outline: windows, buildErrors, pullCounts, longCounters, windowCopies, readOnly, protocol, reIterate, close, oneShot, eagerParity, failingSource
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableSlidingTest {

    private static final int HUNDRED = 100;

    private static List<Integer> range(int from, int to) {
        return IntStream.rangeClosed(from, to).boxed().collect(Collectors.toList());
    }

    private static List<List<Integer>> windows(LazyEnumerable<EnumerableList<Integer>> view) {
        return copies(view.toList());
    }

    private static List<List<Integer>> copies(List<EnumerableList<Integer>> windows) {
        List<List<Integer>> copy = new ArrayList<>();
        for (EnumerableList<Integer> window : windows) {
            copy.add(new ArrayList<>(window));
        }
        return copy;
    }

    private static List<Integer> list(Integer... values) {
        List<Integer> out = new ArrayList<>();
        for (Integer value : values) {
            out.add(value);
        }
        return out;
    }

    @SafeVarargs
    private static List<List<Integer>> nested(List<Integer>... values) {
        List<List<Integer>> out = new ArrayList<>();
        for (List<Integer> value : values) {
            out.add(value);
        }
        return out;
    }

    // literal windows

    @Test
    void slidingOfThreeOverEightGivesSixOverlappingWindows() {
        List<List<Integer>> expected = nested(list(1, 2, 3), list(2, 3, 4), list(3, 4, 5),
                list(4, 5, 6), list(5, 6, 7), list(6, 7, 8));
        assertEquals(6, expected.size());

        assertEquals(expected, windows(LazyEnumerable.from(range(1, 8)).sliding(3)));
    }

    @Test
    void slidingOfTwoWithStepTwoGivesFourWindows() {
        List<List<Integer>> expected =
                nested(list(1, 2), list(3, 4), list(5, 6), list(7, 8));
        assertEquals(4, expected.size());

        assertEquals(expected, windows(LazyEnumerable.from(range(1, 8)).sliding(2, 2)));
    }

    @Test
    void slidingOfTwoWithStepThreeSkipsOneItemBetweenWindows() {
        List<List<Integer>> expected = nested(list(1, 2), list(4, 5), list(7, 8));
        assertEquals(3, expected.size());

        assertEquals(expected, windows(LazyEnumerable.from(range(1, 8)).sliding(2, 3)));
    }

    @Test
    void sourceShorterThanSizeGivesNoWindow() {
        LazyEnumerable<Integer> source = LazyEnumerable.from(range(1, 2));
        assertEquals(list(1, 2), source.toList());

        assertTrue(source.sliding(3).toList().isEmpty());
        assertTrue(source.sliding(3, 2).toList().isEmpty());
    }

    @Test
    void sourceOfExactlySizeGivesOneWindow() {
        assertEquals(nested(list(1, 2, 3)),
                windows(LazyEnumerable.from(range(1, 3)).sliding(3)));
    }

    @Test
    void emptySourceGivesNoWindow() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of());

        assertTrue(LazyEnumerable.from(source).sliding(1).toList().isEmpty());
        assertEquals(0, source.nextCalls());
        assertTrue(LazyEnumerable.from(source).sliding(1).isEmpty());
        assertEquals(0, LazyEnumerable.from(source).sliding(2, 2).count());
    }

    @Test
    void defaultStepGivesTheSameWindowsAsStepOne() {
        LazyEnumerable<Integer> source = LazyEnumerable.from(range(1, 5));
        List<List<Integer>> expected = nested(list(1, 2, 3), list(2, 3, 4), list(3, 4, 5));
        assertEquals(3, expected.size());

        assertEquals(expected, windows(source.sliding(3)));
        assertEquals(expected, windows(source.sliding(3, 1)));
    }

    @Test
    void windowsEqualTheEagerSlidingOfTheSameInput() {
        List<Integer> input = range(1, 8);
        List<List<Integer>> expected = nested(list(1, 2, 3), list(3, 4, 5), list(5, 6, 7));
        assertEquals(3, expected.size());

        assertEquals(expected, windows(LazyEnumerable.from(input).sliding(3, 2)));
        assertEquals(expected,
                copies(LazyEnumerable.from(input).eager().sliding(3, 2)));
        assertEquals(copies(LazyEnumerable.from(input).eager().sliding(2)),
                windows(LazyEnumerable.from(input).sliding(2)));
    }

    // build errors

    @Test
    void sizeBelowOneThrowsSizeTooSmallAtBuildWithNoRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> view.sliding(0));

        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.explicitHasNextCalls());
    }

    @Test
    void stepBelowOneThrowsStepTooSmallAtBuildWithNoRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> view.sliding(2, 0));

        assertEquals(DiwanCollectionsErrorCode.STEP_TOO_SMALL, error.errorCode());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.explicitHasNextCalls());
    }

    @Test
    void sizeAndStepBothZeroReportSizeFirst() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> view.sliding(0, 0));

        assertEquals(DiwanCollectionsErrorCode.SIZE_TOO_SMALL, error.errorCode());
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void validSlidingReadsNothingWhenBuilt() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, HUNDRED));

        LazyEnumerable.from(source).sliding(2);
        LazyEnumerable.from(source).sliding(3, 5);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    // pull counts

    @Test
    void slidingOfTwoTakeOnePullsTwoAndTakeTwoPullsThree() {
        PullCountingIterable<Integer> one = new PullCountingIterable<>(range(1, HUNDRED));
        PullCountingIterable<Integer> two = new PullCountingIterable<>(range(1, HUNDRED));

        List<List<Integer>> first = windows(LazyEnumerable.from(one).sliding(2).take(1));
        List<List<Integer>> second = windows(LazyEnumerable.from(two).sliding(2).take(2));

        assertEquals(nested(list(1, 2)), first);
        assertEquals(nested(list(1, 2), list(2, 3)), second);
        assertEquals(2, one.nextCalls());
        assertEquals(3, two.nextCalls());
    }

    @Test
    void slidingOfThreeWithStepFiveTakeThreePullsThirteen() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, HUNDRED));

        List<List<Integer>> read = windows(LazyEnumerable.from(source).sliding(3, 5).take(3));

        assertEquals(nested(list(1, 2, 3), list(6, 7, 8), list(11, 12, 13)), read);
        assertEquals(13, source.nextCalls());
    }

    // long counters, each empty result next to a positive control

    @Test
    void stepOneOverThreeItemsGivesTwoWindowsAsPositiveControl() {
        assertEquals(nested(list(1, 2), list(2, 3)),
                windows(LazyEnumerable.from(range(1, 3)).sliding(2, 1)));
    }

    @Test
    void sizeThreeWithMaxStepOverThreeItemsGivesTheOneWindow() {
        assertEquals(nested(list(1, 2, 3)),
                windows(LazyEnumerable.from(range(1, 3)).sliding(3, Integer.MAX_VALUE)));
    }

    @Test
    void sizeTwoWithMaxStepOverThreeItemsGivesOnlyTheFirstWindow() {
        assertEquals(nested(list(1, 2)),
                windows(LazyEnumerable.from(range(1, 3)).sliding(2, Integer.MAX_VALUE)));
    }

    @Test
    void sizeThreeWithMaxStepOverFiveItemsGivesOnlyTheFirstWindow() {
        assertEquals(nested(list(1, 2, 3)),
                windows(LazyEnumerable.from(range(1, 5)).sliding(3, Integer.MAX_VALUE)));
    }

    @Test
    void maxSizeWithMaxStepOverThreeItemsGivesNoWindowAndWrapsNothing() {
        LazyEnumerable<Integer> source = LazyEnumerable.from(range(1, 3));
        assertEquals(nested(list(1, 2, 3)), windows(source.sliding(3, Integer.MAX_VALUE)));

        assertTrue(source.sliding(Integer.MAX_VALUE, Integer.MAX_VALUE).toList().isEmpty());
        assertEquals(0, source.sliding(Integer.MAX_VALUE, Integer.MAX_VALUE).count());
    }

    @Test
    void maxSizeWithDefaultStepOverThreeItemsGivesNoWindow() {
        LazyEnumerable<Integer> source = LazyEnumerable.from(range(1, 3));
        assertEquals(nested(list(1, 2)), windows(source.sliding(2)).subList(0, 1));

        assertTrue(source.sliding(Integer.MAX_VALUE).toList().isEmpty());
    }

    // copied, read-only windows

    @Test
    void windowKeptWhileLaterWindowsAreReadStaysEqual() {
        LazyEnumerable<EnumerableList<Integer>> view =
                LazyEnumerable.from(range(1, 4)).sliding(2);
        Iterator<EnumerableList<Integer>> pass = view.iterator();
        assertTrue(pass.hasNext());
        EnumerableList<Integer> first = pass.next();
        assertEquals(list(1, 2), first);

        EnumerableList<Integer> second = pass.next();
        EnumerableList<Integer> third = pass.next();

        assertEquals(list(2, 3), second);
        assertEquals(list(3, 4), third);
        assertEquals(list(1, 2), first);
        assertEquals(2, first.size());
        assertFalse(pass.hasNext());
    }

    @Test
    void everyWindowIsReadOnly() {
        List<EnumerableList<Integer>> read =
                LazyEnumerable.from(range(1, 6)).sliding(3, 2).toList();

        assertEquals(2, read.size());
        for (EnumerableList<Integer> window : read) {
            assertEquals(3, window.size());
            LazyFixtures.assertReadOnly(window);
        }
        assertEquals(list(1, 2, 3), read.get(0));
        assertEquals(list(3, 4, 5), read.get(1));
    }

    // iterator protocol

    @Test
    void sizeOnlyHasNextTwiceThenNextPullsOneWindow() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 5));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        EnumerableList<Integer> window = pass.next();

        assertEquals(list(1, 2), window);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void sizeOnlyNextWithoutHasNextGivesTheWindow() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 5));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2).iterator();

        EnumerableList<Integer> window = pass.next();

        assertEquals(list(1, 2), window);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void sizeOnlyNextPastTheEndThrowsWithoutAskingTheSourceAgain() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 3));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2).iterator();
        assertEquals(list(1, 2), pass.next());
        assertEquals(list(2, 3), pass.next());
        assertFalse(pass.hasNext());
        List<String> logAtEnd = source.callLog();

        assertThrows(NoSuchElementException.class, pass::next);
        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(logAtEnd, source.callLog());
    }

    @Test
    void sizeOnlyNextPastTheEndWithoutHasNextStopsAskingTheSource() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 3));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2).iterator();
        assertEquals(list(1, 2), pass.next());
        assertEquals(list(2, 3), pass.next());
        assertThrows(NoSuchElementException.class, pass::next);
        List<String> logAtEnd = source.callLog();

        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(logAtEnd, source.callLog());
    }

    @Test
    void sizeOnlyEmptySourceAsksOnceBeforeTheEnd() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of());
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2).iterator();

        assertFalse(pass.hasNext());

        assertEquals(0, source.nextCalls());
        assertEquals(1, source.explicitHasNextCalls());
    }

    @Test
    void stepHasNextTwiceThenNextPullsOneWindow() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 8));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2, 3).iterator();

        assertTrue(pass.hasNext());
        assertTrue(pass.hasNext());
        EnumerableList<Integer> window = pass.next();

        assertEquals(list(1, 2), window);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void stepNextWithoutHasNextGivesTheWindow() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 8));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2, 3).iterator();

        EnumerableList<Integer> window = pass.next();

        assertEquals(list(1, 2), window);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void stepNextPastThePartialLastWindowThrowsWithoutAskingTheSourceAgain() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 4));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(3, 2).iterator();
        assertEquals(list(1, 2, 3), pass.next());
        assertFalse(pass.hasNext());
        List<String> logAtEnd = source.callLog();

        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(logAtEnd, source.callLog());
    }

    @Test
    void stepNextPastTheEndAfterTheSkipThrowsWithoutAskingTheSourceAgain() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 5));
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2, 2).iterator();
        assertEquals(list(1, 2), pass.next());
        assertEquals(list(3, 4), pass.next());
        assertFalse(pass.hasNext());
        List<String> logAtEnd = source.callLog();

        assertThrows(NoSuchElementException.class, pass::next);
        assertThrows(NoSuchElementException.class, pass::next);

        assertEquals(logAtEnd, source.callLog());
    }

    @Test
    void stepEmptySourceAsksOnceBeforeTheEnd() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(List.of());
        Iterator<EnumerableList<Integer>> pass =
                LazyEnumerable.from(source).sliding(2, 3).iterator();

        assertFalse(pass.hasNext());

        assertEquals(0, source.nextCalls());
        assertEquals(1, source.explicitHasNextCalls());
    }

    // re-iterate, close, second pass

    @Test
    void readingTheViewTwiceGivesTheSameWindowsAndTwoIterators() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(range(1, 5));
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source).sliding(3);
        List<List<Integer>> expected = nested(list(1, 2, 3), list(2, 3, 4), list(3, 4, 5));
        assertEquals(3, expected.size());

        assertEquals(expected, windows(view));
        assertEquals(expected, windows(view));

        assertEquals(2, source.iteratorCalls());
    }

    @Test
    void takeOneOfSlidingClosesTheSourceOnceAtTheFirstWindow() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(range(1, HUNDRED));
        List<Integer> closesSeen = new ArrayList<>();

        List<List<Integer>> read = copies(LazyEnumerable.from(source).sliding(2).take(1)
                .tapEach(w -> closesSeen.add(source.closeCount())).toList());

        assertEquals(nested(list(1, 2)), read);
        assertEquals(list(1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void takeThreeOfSlidingClosesTheSourceOnceAtTheThirdWindow() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(range(1, HUNDRED));
        List<Integer> closesSeen = new ArrayList<>();

        List<List<Integer>> read = copies(LazyEnumerable.from(source).sliding(3, 5).take(3)
                .tapEach(w -> closesSeen.add(source.closeCount())).toList());

        assertEquals(nested(list(1, 2, 3), list(6, 7, 8), list(11, 12, 13)), read);
        assertEquals(list(0, 0, 1), closesSeen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstOnSlidingClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(range(1, HUNDRED));

        EnumerableList<Integer> first = LazyEnumerable.from(source).sliding(2).findFirst().get();

        assertEquals(list(1, 2), first);
        assertEquals(1, source.closeCount());
    }

    @Test
    void slidingOverAnEmptySourceClosesOnceAtTheEnd() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of());

        assertTrue(LazyEnumerable.from(source).sliding(2).toList().isEmpty());

        assertEquals(1, source.closeCount());
    }

    @Test
    void secondPassOverAOneShotSourceThrowsTheSourcesException() {
        OneShotSource<Integer> source = new OneShotSource<>(range(1, 4));
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source).sliding(2);
        assertEquals(nested(list(1, 2), list(2, 3), list(3, 4)), windows(view));

        IllegalStateException failure =
                assertThrows(IllegalStateException.class, view::toList);

        assertEquals("one-shot source was already read", failure.getMessage());
    }

    @Test
    void secondPassOverACloseableSourceClosesOncePerPass() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(range(1, 4));
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source).sliding(2, 2);

        assertEquals(nested(list(1, 2), list(3, 4)), windows(view));
        assertEquals(nested(list(1, 2), list(3, 4)), windows(view));

        assertEquals(2, source.closeCount());
    }

    // source failure mid-window

    @Test
    void anAssertionErrorFromNextMidWindowIsRethrownWithNoPartialWindow() {
        AssertionError failure = new AssertionError("boom");
        FailingPassSource<Integer> source =
                FailingPassSource.failingInNext(range(1, 5), 2, failure);
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source).sliding(3);

        AssertionError thrown = assertThrows(AssertionError.class, view::toList);

        assertSame(failure, thrown);
        assertFailsWithNoWindowThenFinished(view.iterator(), failure);
    }

    @Test
    void anAssertionErrorFromHasNextMidWindowIsRethrownWithNoPartialWindow() {
        AssertionError failure = new AssertionError("boom");
        FailingPassSource<Integer> source =
                FailingPassSource.failingInHasNext(range(1, 5), 2, failure);
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source).sliding(3);

        AssertionError thrown = assertThrows(AssertionError.class, view::toList);

        assertSame(failure, thrown);
        assertFailsWithNoWindowThenFinished(view.iterator(), failure);
    }

    @Test
    void anAssertionErrorMidWindowClosesTheSourceOnce() {
        AssertionError failure = new AssertionError("callback failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(range(1, 5));
        LazyEnumerable<EnumerableList<Integer>> view = LazyEnumerable.from(source)
                .tapEach(x -> {
                    if (x == 2) {
                        throw failure;
                    }
                })
                .sliding(3);

        AssertionError thrown = assertThrows(AssertionError.class, view::toList);

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    private static void assertFailsWithNoWindowThenFinished(
            Iterator<EnumerableList<Integer>> pass, AssertionError failure) {
        List<EnumerableList<Integer>> seen = new ArrayList<>();
        AssertionError thrown = assertThrows(AssertionError.class, () -> {
            while (pass.hasNext()) {
                seen.add(pass.next());
            }
        });

        assertSame(failure, thrown);
        assertTrue(seen.isEmpty());
        assertFalse(pass.hasNext());
    }
}
