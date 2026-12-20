// --- about start ---
// desc: Tests the chunkWhile pipe: runs, the live view, one look-ahead, iterator protocol,
//   failures and close.
// outline: LazyChunkWhileTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiPredicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.LazyFixtures;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyChunkWhile} through pipes built over lists. */
class LazyChunkWhileTest {

    private static final BiPredicate<String, List<String>> SAME_AS_LAST =
            (element, run) -> element.equals(run.get(run.size() - 1));

    private static final List<String> SEVEN = List.of("A", "A", "B", "B", "C", "C", "C");

    private static <T> Pipe<T> sourcePipe(Iterable<T> source) {
        return guard -> {
            guard.markStarted();
            Iterator<T> items = source.iterator();
            return new PullIterator<T>(guard) {
                @Override
                boolean advance() {
                    if (!items.hasNext()) {
                        return false;
                    }
                    setNext(items.next());
                    return true;
                }
            };
        };
    }

    private static PassGuard closingGuard(AtomicInteger closes) {
        return new PassGuard(closes::incrementAndGet);
    }

    private static <T> PullIterator<EnumerableList<T>> open(
            Iterable<T> source, BiPredicate<? super T, ? super List<T>> test, PassGuard guard) {
        return LazyChunkWhile.chunkWhile(sourcePipe(source), test).open(guard);
    }

    private static <T> PullIterator<EnumerableList<T>> open(
            Iterable<T> source, BiPredicate<? super T, ? super List<T>> test) {
        return open(source, test, new PassGuard(null));
    }

    private static <T> List<EnumerableList<T>> readAll(PullIterator<EnumerableList<T>> it) {
        List<EnumerableList<T>> runs = new ArrayList<>();
        while (it.hasNext()) {
            runs.add(it.next());
        }
        return runs;
    }

    @Test
    void groupsConsecutiveElementsWhileTheTestHolds() {
        AtomicInteger calls = new AtomicInteger();
        BiPredicate<String, List<String>> counting = (element, run) -> {
            calls.incrementAndGet();
            return SAME_AS_LAST.test(element, run);
        };

        List<EnumerableList<String>> runs = readAll(open(SEVEN, counting));

        assertEquals(3, runs.size());
        assertIterableEquals(List.of("A", "A"), runs.get(0));
        assertIterableEquals(List.of("B", "B"), runs.get(1));
        assertIterableEquals(List.of("C", "C", "C"), runs.get(2));
        assertEquals(6, calls.get());
    }

    @Test
    void pullsOneRunAtATimeWithOneLookAheadOnly() {
        PullCountingIterable<String> source = new PullCountingIterable<>(SEVEN);

        PullIterator<EnumerableList<String>> it = open(source, SAME_AS_LAST);
        assertEquals(0, source.explicitNextCalls());
        EnumerableList<String> first = it.next();

        assertIterableEquals(List.of("A", "A"), first);
        assertEquals(3, source.explicitNextCalls());
        readAll(it);
        assertEquals(7, source.explicitNextCalls());
    }

    @Test
    void doesNotCallTheTestForTheFirstElementOfARun() {
        List<String> seen = new ArrayList<>();
        BiPredicate<String, List<String>> recording = (element, run) -> {
            seen.add(element);
            return SAME_AS_LAST.test(element, run);
        };

        readAll(open(List.of("A", "A", "B", "B"), recording));

        assertEquals(List.of("A", "B", "B"), seen);
    }

    @Test
    void passesALiveReadOnlyViewOfTheOpenRunAndKeptViewsShowFinishedRuns() {
        List<List<String>> views = new ArrayList<>();
        List<List<String>> snapshots = new ArrayList<>();
        AtomicInteger probes = new AtomicInteger();
        BiPredicate<String, List<String>> recording = (element, run) -> {
            views.add(run);
            snapshots.add(new ArrayList<>(run));
            if (run.size() >= 2) {
                LazyFixtures.assertReadOnly(run);
                probes.incrementAndGet();
            }
            return SAME_AS_LAST.test(element, run);
        };

        List<EnumerableList<String>> runs = readAll(open(List.of("A", "A", "A", "B"), recording));

        assertEquals(List.of(List.of("A"), List.of("A", "A"), List.of("A", "A", "A")), snapshots);
        assertTrue(probes.get() > 0);
        assertSame(views.get(0), views.get(1));
        assertSame(views.get(1), views.get(2));
        assertIterableEquals(List.of("A", "A", "A"), views.get(0));
        assertEquals(2, runs.size());
        assertIterableEquals(List.of("B"), runs.get(1));
    }

    @Test
    void emitsReadOnlyIndependentRunsThatStayUnchangedAfterMorePulls() {
        PullIterator<EnumerableList<String>> it = open(SEVEN, SAME_AS_LAST);

        EnumerableList<String> first = it.next();
        EnumerableList<String> second = it.next();
        EnumerableList<String> third = it.next();

        assertEquals(2, first.size());
        assertIterableEquals(List.of("A", "A"), first);
        assertIterableEquals(List.of("B", "B"), second);
        assertIterableEquals(List.of("C", "C", "C"), third);
        LazyFixtures.assertReadOnly(first);
        LazyFixtures.assertReadOnly(second);
        LazyFixtures.assertReadOnly(third);
        assertIterableEquals(List.of("A", "A"), first);
    }

    @Test
    void givesNoRunForAnEmptySourceAndChecksTheSourceOnce() {
        PullCountingIterable<String> source = new PullCountingIterable<>(List.of());
        AtomicInteger calls = new AtomicInteger();

        PullIterator<EnumerableList<String>> it = open(source, (e, run) -> {
            calls.incrementAndGet();
            return true;
        });

        assertFalse(it.hasNext());
        assertFalse(it.hasNext());
        assertEquals(1, source.explicitHasNextCalls());
        assertEquals(0, source.explicitNextCalls());
        assertEquals(0, calls.get());
    }

    @Test
    void givesOneRunForASingleItemWithoutCallingTheTest() {
        AtomicInteger calls = new AtomicInteger();

        List<EnumerableList<String>> runs = readAll(open(List.of("A"), (e, run) -> {
            calls.incrementAndGet();
            return true;
        }));

        assertEquals(1, runs.size());
        assertIterableEquals(List.of("A"), runs.get(0));
        assertEquals(0, calls.get());
    }

    @Test
    void givesOneRunWhenEveryElementIsAccepted() {
        List<EnumerableList<String>> runs = readAll(open(List.of("A", "A", "A"), SAME_AS_LAST));

        assertEquals(1, runs.size());
        assertIterableEquals(List.of("A", "A", "A"), runs.get(0));
    }

    @Test
    void givesALastOneElementRunAfterACarry() {
        List<EnumerableList<String>> runs = readAll(open(List.of("A", "A", "B"), SAME_AS_LAST));

        assertEquals(2, runs.size());
        assertIterableEquals(List.of("A", "A"), runs.get(0));
        assertIterableEquals(List.of("B"), runs.get(1));
    }

    @Test
    void keepsNullElementsInTheirRuns() {
        List<String> items = Arrays.asList(null, null, "B", null);
        BiPredicate<String, List<String>> test =
                (element, run) -> Objects.equals(element, run.get(run.size() - 1));

        List<EnumerableList<String>> runs = readAll(open(items, test));

        assertEquals(3, runs.size());
        assertIterableEquals(Arrays.asList(null, null), runs.get(0));
        assertIterableEquals(List.of("B"), runs.get(1));
        assertIterableEquals(Arrays.asList((String) null), runs.get(2));
    }

    @Test
    void hasNextTwiceThenNextPullsOneRunOnly() {
        PullCountingIterable<String> source =
                new PullCountingIterable<>(List.of("A", "A", "B", "B"));
        PullIterator<EnumerableList<String>> it = open(source, SAME_AS_LAST);

        assertTrue(it.hasNext());
        assertTrue(it.hasNext());
        EnumerableList<String> run = it.next();

        assertIterableEquals(List.of("A", "A"), run);
        assertEquals(3, source.explicitNextCalls());
    }

    @Test
    void nextWorksWithoutHasNext() {
        PullIterator<EnumerableList<String>> it = open(List.of("A", "A", "B"), SAME_AS_LAST);

        assertIterableEquals(List.of("A", "A"), it.next());
        assertIterableEquals(List.of("B"), it.next());
    }

    @Test
    void nextPastTheEndThrowsWithoutAskingTheSourceAgain() {
        PullCountingIterable<String> source = new PullCountingIterable<>(List.of("A", "A", "B"));
        PullIterator<EnumerableList<String>> it = open(source, SAME_AS_LAST);
        readAll(it);
        List<String> logBefore = source.callLog();

        assertThrows(NoSuchElementException.class, it::next);
        assertFalse(it.hasNext());

        assertEquals(logBefore, source.callLog());
    }

    @Test
    void nextPastTheEndOfARunWithoutCarryThrowsWithoutAskingTheSourceAgain() {
        PullCountingIterable<String> source = new PullCountingIterable<>(List.of("A", "A"));
        PullIterator<EnumerableList<String>> it = open(source, SAME_AS_LAST);
        it.next();
        List<String> logBefore = source.callLog();

        assertThrows(NoSuchElementException.class, it::next);

        assertEquals(logBefore, source.callLog());
    }

    @Test
    void throwingTestRethrowsTheSameObjectClosesOnceAndEmitsNoPartialRun() {
        AtomicInteger closes = new AtomicInteger();
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException boom = new IllegalStateException("boom");
        PullIterator<EnumerableList<String>> it = open(List.of("A", "A", "A", "A"), (e, run) -> {
            calls.incrementAndGet();
            if (run.size() == 2) {
                throw boom;
            }
            return true;
        }, closingGuard(closes));

        assertSame(boom, assertThrows(IllegalStateException.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
        assertEquals(2, calls.get());
        assertEquals(1, closes.get());
    }

    @Test
    void assertionErrorFromTheSourceHasNextMidRunPassesThroughAndClosesOnce() {
        AssertionError failure = new AssertionError("source");
        AtomicInteger closes = new AtomicInteger();
        AtomicInteger calls = new AtomicInteger();
        FailingPassSource<String> source = FailingPassSource.failingInHasNext(
                List.of("A", "A", "A"), 2, failure);
        PullIterator<EnumerableList<String>> it = open(source, (e, run) -> {
            calls.incrementAndGet();
            return true;
        }, closingGuard(closes));

        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertEquals(1, calls.get());
    }

    @Test
    void assertionErrorFromTheSourceNextMidRunPassesThroughAndClosesOnce() {
        AssertionError failure = new AssertionError("source");
        AtomicInteger closes = new AtomicInteger();
        AtomicInteger calls = new AtomicInteger();
        FailingPassSource<String> source = FailingPassSource.failingInNext(
                List.of("A", "A", "A"), 2, failure);
        PullIterator<EnumerableList<String>> it = open(source, (e, run) -> {
            calls.incrementAndGet();
            return true;
        }, closingGuard(closes));

        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertEquals(1, calls.get());
    }

    @Test
    void closesOnceAtTheKthRunWhenTheReaderStopsEarly() {
        AtomicInteger closes = new AtomicInteger();
        PullIterator<EnumerableList<String>> it = open(SEVEN, SAME_AS_LAST, closingGuard(closes));

        it.next();
        assertEquals(0, closes.get());
        it.next();
        assertEquals(0, closes.get());
        it.close();
        it.close();

        assertEquals(1, closes.get());
    }

    @Test
    void closesOnceAtTheEndAlsoForAnEmptySource() {
        AtomicInteger closes = new AtomicInteger();
        PullIterator<EnumerableList<String>> full =
                open(SEVEN, SAME_AS_LAST, closingGuard(closes));
        readAll(full);
        assertEquals(1, closes.get());

        AtomicInteger emptyCloses = new AtomicInteger();
        PullIterator<EnumerableList<String>> empty =
                open(List.<String>of(), SAME_AS_LAST, closingGuard(emptyCloses));
        assertFalse(empty.hasNext());
        assertFalse(empty.hasNext());

        assertEquals(1, emptyCloses.get());
    }
}
