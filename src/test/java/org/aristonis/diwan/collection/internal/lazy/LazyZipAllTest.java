// --- about start ---
// desc: Tests the lazy zipAll step at pipe level: pairs and null pads, per-side call logs, the
//   late open of the other side, the left split guard, close counts for own and raw other
//   sides, nested zipAlls and failures.
// outline: LazyZipAllTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyZip} through pipes built over {@link LazySources}. */
class LazyZipAllTest {

    private static final BiFunction<Object, Object, String> JOIN = (a, b) -> a + "," + b;

    private static <T, U> Pipe<String> zipAll(Pipe<T> left, Iterable<U> other) {
        return LazyZip.zipAll(left, other, JOIN);
    }

    private static <T> Pipe<T> from(Iterable<T> source) {
        return LazySources.fromIterable(source);
    }

    private static <T> List<T> readAll(Pipe<T> pipe, PassGuard guard) {
        List<T> out = new ArrayList<>();
        Iterator<T> it = pipe.open(guard);
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    private static List<String> readAll(Pipe<String> pipe) {
        return readAll(pipe, new PassGuard(null));
    }

    private static PassGuard closingGuard(AtomicInteger closes) {
        return new PassGuard(closes::incrementAndGet);
    }

    private static <T> Iterable<T> ownPass(List<T> items, AtomicInteger closes) {
        return () -> {
            PassGuard guard = new PassGuard(closes::incrementAndGet);
            return from(items).open(guard);
        };
    }

    private static List<String> rounds(int count, boolean endsWithFalse) {
        List<String> log = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            log.add("hasNext:true");
            log.add("next");
        }
        if (endsWithFalse) {
            log.add("hasNext:false");
        }
        return log;
    }

    @Test
    void zipAllPairsByPositionAndPadsTheShorterOtherWithNull() {
        List<String> result = readAll(zipAll(from(List.of(1, 2, 3)), List.of(10, 20)));

        assertEquals(List.of("1,10", "2,20", "3,null"), result);
    }

    @Test
    void zipAllPadsTheShorterLeftWithNull() {
        List<String> result = readAll(zipAll(from(List.of(1)), List.of(10, 20, 30)));

        assertEquals(List.of("1,10", "null,20", "null,30"), result);
    }

    @Test
    void zipAllKeepsNullItemsOnBothSidesAsRealElements() {
        List<String> result = readAll(
                zipAll(from(Arrays.asList(null, 2)), Arrays.asList(5, null)));

        assertEquals(List.of("null,5", "2,null"), result);
    }

    @Test
    void zipAllOfTwoEmptySidesGivesNothing() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(List.of());
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of());

        List<String> result = readAll(zipAll(from(left), right));

        assertTrue(result.isEmpty());
        assertEquals(List.of("hasNext:false"), left.callLog());
        assertEquals(List.of("hasNext:false"), right.callLog());
    }

    @Test
    void zipAllPassesNullToTheCombinerForAFinishedSide() {
        List<Object> seen = new ArrayList<>();
        Pipe<String> pipe = LazyZip.zipAll(from(List.of(1)), List.of(10, 20), (a, b) -> {
            seen.add(a);
            return "x";
        });

        readAll(pipe);

        assertEquals(Arrays.asList(1, null), seen);
    }

    @Test
    void zipAllOpensTheOtherSideOnlyInTheFirstPull() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(List.of(1));
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(10));
        Pipe<String> pipe = zipAll(from(left), right);
        assertEquals(0, right.iteratorCalls());

        Iterator<String> it = pipe.open(new PassGuard(null));

        assertEquals(0, right.iteratorCalls());
        assertTrue(it.hasNext());
        assertEquals(1, right.iteratorCalls());
        assertEquals(1, left.iteratorCalls());
    }

    @Test
    void zipAllAsksAShorterLeftSideOncePerRoundAndNeverAfterFalse() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> right =
                new PullCountingIterable<>(List.of(10, 20, 30, 40));

        readAll(zipAll(from(left), right));

        assertEquals(rounds(2, true), left.callLog());
        assertEquals(rounds(4, true), right.callLog());
    }

    @Test
    void zipAllAsksAShorterOtherSideOncePerRoundAndNeverAfterFalse() {
        PullCountingIterable<Integer> left =
                new PullCountingIterable<>(List.of(10, 20, 30, 40));
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(1, 2));

        readAll(zipAll(from(left), right));

        assertEquals(rounds(4, true), left.callLog());
        assertEquals(rounds(2, true), right.callLog());
    }

    @Test
    void zipAllTakeOneOverLongSourcesPullsOnePairAndCallsTheCombinerOnce() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(range100());
        PullCountingIterable<Integer> right = new PullCountingIterable<>(range100());
        AtomicInteger combined = new AtomicInteger();
        Pipe<String> zipped = LazyZip.zipAll(from(left), right, (a, b) -> {
            combined.incrementAndGet();
            return a + "," + b;
        });

        List<String> result = readAll(LazySlicing.take(zipped, 1));

        assertEquals(List.of("0,0"), result);
        assertEquals(rounds(1, false), left.callLog());
        assertEquals(rounds(1, false), right.callLog());
        assertEquals(1, combined.get());
    }

    private static List<Integer> range100() {
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            items.add(i);
        }
        return items;
    }

    @Test
    void zipAllHasNextTwiceThenNextPullsOnePair() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(List.of(1, 2));
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(10, 20));
        Iterator<String> it = zipAll(from(left), right).open(new PassGuard(null));

        assertTrue(it.hasNext());
        assertTrue(it.hasNext());
        assertEquals("1,10", it.next());

        assertEquals(rounds(1, false), left.callLog());
        assertEquals(rounds(1, false), right.callLog());
    }

    @Test
    void zipAllNextWorksWithoutHasNextAndPastTheEndThrowsWithoutFurtherCalls() {
        PullCountingIterable<Integer> left = new PullCountingIterable<>(List.of(1));
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(10));
        Iterator<String> it = zipAll(from(left), right).open(new PassGuard(null));

        assertEquals("1,10", it.next());
        assertThrows(NoSuchElementException.class, it::next);
        int leftCalls = left.callLog().size();
        int rightCalls = right.callLog().size();
        assertThrows(NoSuchElementException.class, it::next);
        assertFalse(it.hasNext());

        assertEquals(leftCalls, left.callLog().size());
        assertEquals(rightCalls, right.callLog().size());
    }

    @Test
    void zipAllAsksTheOtherSideForANewIteratorOnEveryPass() {
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(10, 20));
        Pipe<String> pipe = zipAll(from(List.of(1, 2)), right);

        List<String> first = readAll(pipe);
        List<String> second = readAll(pipe);

        assertEquals(List.of("1,10", "2,20"), first);
        assertEquals(first, second);
        assertEquals(2, right.iteratorCalls());
    }

    @Test
    void zipAllOfAOneShotOtherThrowsTheSameExceptionOnTheSecondPassAtTheFirstPull() {
        OneShotSource<Integer> right = new OneShotSource<>(List.of(10, 20));
        Pipe<String> pipe = zipAll(from(List.of(1, 2)), right);
        readAll(pipe);

        Iterator<String> it = pipe.open(new PassGuard(null));

        assertThrows(IllegalStateException.class, it::hasNext);
        assertFalse(it.hasNext());
    }

    @Test
    void zipAllClosesTheChainSourceOnceAtTheEnd() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2));

        readAll(zipAll(from(chain), List.of(10, 20, 30)), new PassGuard(chain::close));

        assertEquals(1, chain.closeCount());
    }

    @Test
    void zipAllClosesTheChainSourceAtOnceWhenTheLeftSideEndsWhileTheOtherContinues() {
        AtomicInteger chainCloses = new AtomicInteger();
        AtomicInteger otherCloses = new AtomicInteger();
        Pipe<String> pipe = zipAll(from(List.of(1)), ownPass(List.of(10, 20, 30), otherCloses));
        Iterator<String> it = pipe.open(closingGuard(chainCloses));

        assertEquals("1,10", it.next());
        assertEquals("null,20", it.next());

        assertEquals(1, chainCloses.get());
        assertEquals(0, otherCloses.get());
        assertEquals("null,30", it.next());
        assertFalse(it.hasNext());
        assertEquals(1, chainCloses.get());
        assertEquals(1, otherCloses.get());
    }

    @Test
    void zipAllTakeOneClosesTheChainSourceAndAnOwnOtherPassOnce() {
        AtomicInteger chainCloses = new AtomicInteger();
        AtomicInteger otherCloses = new AtomicInteger();
        Pipe<String> pipe = LazySlicing.take(
                zipAll(from(List.of(1, 2)), ownPass(List.of(10, 20), otherCloses)), 1);

        List<String> result = readAll(pipe, closingGuard(chainCloses));

        assertEquals(List.of("1,10"), result);
        assertEquals(1, chainCloses.get());
        assertEquals(1, otherCloses.get());
    }

    @Test
    void zipAllReleasesAnOwnOtherPassWhenItIsUsedUp() {
        AtomicInteger otherCloses = new AtomicInteger();
        PassGuard guard = new PassGuard(null);
        Iterator<String> it =
                zipAll(from(List.of(1, 2, 3)), ownPass(List.of(10), otherCloses)).open(guard);

        assertEquals("1,10", it.next());
        assertEquals(1, guard.childCount());
        assertEquals("2,null", it.next());

        assertEquals(0, guard.childCount());
        assertEquals(1, otherCloses.get());
        assertEquals("3,null", it.next());
        assertFalse(it.hasNext());
        assertEquals(1, otherCloses.get());
    }

    @Test
    void zipAllWithAThrowingCombinerClosesTheChainAndAnOwnOtherPassOnce() {
        AtomicInteger chainCloses = new AtomicInteger();
        AtomicInteger otherCloses = new AtomicInteger();
        IllegalStateException failure = new IllegalStateException("combiner");
        Pipe<String> pipe = LazyZip.zipAll(from(List.of(1, 2)), ownPass(List.of(10, 20), otherCloses),
                (a, b) -> {
                    throw failure;
                });
        Iterator<String> it = pipe.open(closingGuard(chainCloses));

        assertSame(failure, assertThrows(IllegalStateException.class, it::hasNext));

        assertEquals(1, chainCloses.get());
        assertEquals(1, otherCloses.get());
        assertFalse(it.hasNext());
    }

    @Test
    void zipAllNeverClosesARawCloseableOther() {
        CloseCountingSource<Integer> other = new CloseCountingSource<>(List.of(10, 20));
        AtomicInteger chainCloses = new AtomicInteger();

        readAll(LazySlicing.take(zipAll(from(List.of(1, 2)), other), 1), closingGuard(chainCloses));
        readAll(zipAll(from(List.of(1, 2)), other), closingGuard(chainCloses));
        Pipe<String> failing = LazyZip.zipAll(from(List.of(1)), other, (a, b) -> {
            throw new IllegalStateException("combiner");
        });
        assertThrows(IllegalStateException.class,
                () -> readAll(failing, closingGuard(chainCloses)));

        assertEquals(0, other.closeCount());
        assertEquals(3, chainCloses.get());
    }

    @Test
    void zipAllWithAKeptOpenChainNeverClosesTheChainSource() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2));
        AtomicInteger otherCloses = new AtomicInteger();

        readAll(zipAll(from(chain), ownPass(List.of(10, 20, 30), otherCloses)), new PassGuard(null));

        assertEquals(0, chain.closeCount());
        assertEquals(1, otherCloses.get());
    }

    @Test
    void zipAllOverTakeZeroNeverOpensTheChainSource() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2));
        AtomicInteger otherCloses = new AtomicInteger();
        Pipe<String> pipe =
                zipAll(LazySlicing.take(from(chain), 0), ownPass(List.of(10), otherCloses));

        List<String> result = readAll(pipe, new PassGuard(chain::close));

        assertEquals(List.of("null,10"), result);
        assertEquals(0, chain.iteratorCalls());
        assertEquals(0, chain.closeCount());
        assertEquals(1, otherCloses.get());
    }

    @Test
    void zipAllRethrowsAnAssertionErrorFromOtherIteratorAndClosesTheChainOnce() {
        AssertionError failure = new AssertionError("other iterator");
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2));
        CloseCountingSource<Integer> other =
                CloseCountingSource.failingIterator(List.of(10), failure);
        Iterator<String> it = zipAll(from(chain), other).open(new PassGuard(chain::close));

        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, chain.closeCount());
        assertFalse(it.hasNext());
        assertEquals(1, chain.closeCount());
    }

    @Test
    void zipAllRethrowsAnAssertionErrorFromTheLeftHasNextMidZip() {
        AssertionError failure = new AssertionError("left hasNext");
        PullCountingIterable<Integer> right = new PullCountingIterable<>(List.of(10, 20));
        AtomicInteger closes = new AtomicInteger();
        Iterator<String> it = zipAll(
                from(FailingPassSource.failingInHasNext(List.of(1, 2), 1, failure)), right)
                .open(closingGuard(closes));

        assertEquals("1,10", it.next());
        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertEquals(rounds(1, false), right.callLog());
    }

    @Test
    void zipAllRethrowsAnAssertionErrorFromTheLeftNextMidZip() {
        AssertionError failure = new AssertionError("left next");
        AtomicInteger closes = new AtomicInteger();
        Iterator<String> it = zipAll(
                from(FailingPassSource.failingInNext(List.of(1, 2), 1, failure)),
                List.of(10, 20)).open(closingGuard(closes));

        assertEquals("1,10", it.next());
        assertSame(failure, assertThrows(AssertionError.class, it::next));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
    }

    @Test
    void zipAllRethrowsAnAssertionErrorFromTheOtherSideMidZip() {
        AssertionError failure = new AssertionError("other next");
        AtomicInteger closes = new AtomicInteger();
        Iterator<String> it = zipAll(from(List.of(1, 2)),
                FailingPassSource.failingInNext(List.of(10, 20), 1, failure))
                .open(closingGuard(closes));

        assertEquals("1,10", it.next());
        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
    }

    @Test
    void zipAllWithAnAssertionErrorFromOtherHasNextClosesTheChainOnce() {
        AssertionError failure = new AssertionError("other hasNext");
        AtomicInteger closes = new AtomicInteger();
        Iterator<String> it = zipAll(from(List.of(1, 2)),
                FailingPassSource.failingInHasNext(List.of(10, 20), 0, failure))
                .open(closingGuard(closes));

        assertSame(failure, assertThrows(AssertionError.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
    }

    private static Pipe<String> nested(CloseCountingSource<Integer> chain,
            AtomicInteger bCloses, AtomicInteger cCloses,
            BiFunction<Object, Object, String> outer) {
        Pipe<String> inner = zipAll(from(chain), ownPass(List.of(10, 20, 30), bCloses));
        return LazyZip.zipAll(inner, ownPass(List.of(7, 8, 9), cCloses), outer);
    }

    @Test
    void nestedZipAllClosesEverySourceOnceOnTakeOne() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2, 3));
        AtomicInteger bCloses = new AtomicInteger();
        AtomicInteger cCloses = new AtomicInteger();

        List<String> result = readAll(
                LazySlicing.take(nested(chain, bCloses, cCloses, JOIN), 1),
                new PassGuard(chain::close));

        assertEquals(List.of("1,10,7"), result);
        assertEquals(1, chain.closeCount());
        assertEquals(1, bCloses.get());
        assertEquals(1, cCloses.get());
    }

    @Test
    void nestedZipAllClosesEverySourceOnceAtTheEnd() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1));
        AtomicInteger bCloses = new AtomicInteger();
        AtomicInteger cCloses = new AtomicInteger();

        List<String> result = readAll(nested(chain, bCloses, cCloses, JOIN),
                new PassGuard(chain::close));

        assertEquals(List.of("1,10,7", "null,20,8", "null,30,9"), result);
        assertEquals(1, chain.closeCount());
        assertEquals(1, bCloses.get());
        assertEquals(1, cCloses.get());
    }

    @Test
    void nestedZipAllWithAThrowingCombinerClosesEverySourceOnce() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2, 3));
        AtomicInteger bCloses = new AtomicInteger();
        AtomicInteger cCloses = new AtomicInteger();
        IllegalStateException failure = new IllegalStateException("outer combiner");
        Pipe<String> pipe = nested(chain, bCloses, cCloses, (a, b) -> {
            throw failure;
        });
        Iterator<String> it = pipe.open(new PassGuard(chain::close));

        assertSame(failure, assertThrows(IllegalStateException.class, it::hasNext));

        assertEquals(1, chain.closeCount());
        assertEquals(1, bCloses.get());
        assertEquals(1, cCloses.get());
    }

    @Test
    void nestedZipAllWithAKeptOpenChainNeverClosesTheChainSource() {
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1, 2));
        AtomicInteger bCloses = new AtomicInteger();
        AtomicInteger cCloses = new AtomicInteger();

        readAll(nested(chain, bCloses, cCloses, JOIN), new PassGuard(null));

        assertEquals(0, chain.closeCount());
        assertEquals(1, bCloses.get());
        assertEquals(1, cCloses.get());
    }

    @Test
    void zipAllKeepsALeftCloseFailureForTheEndOfTheTerminalPass() {
        IllegalStateException failure = new IllegalStateException("close");
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1), failure);
        PullIterator<String> it =
                zipAll(from(chain), List.of(10, 20)).open(new PassGuard(chain::close));
        PullIterator.enterTerminalMode(it);

        List<String> result = new ArrayList<>();
        while (it.hasNext()) {
            result.add(it.next());
        }

        assertEquals(List.of("1,10", "null,20"), result);
        assertSame(failure,
                assertThrows(IllegalStateException.class, () -> PullIterator.finishOwnPass(it)));
        assertEquals(1, chain.closeCount());
    }

    @Test
    void nestedZipAllKeepsACloseFailureOfTheDeepestSplitForTheEndOfTheTerminalPass() {
        IllegalStateException failure = new IllegalStateException("close");
        CloseCountingSource<Integer> chain = new CloseCountingSource<>(List.of(1), failure);
        PullIterator<String> it = nested(chain, new AtomicInteger(), new AtomicInteger(), JOIN)
                .open(new PassGuard(chain::close));
        PullIterator.enterTerminalMode(it);

        while (it.hasNext()) {
            it.next();
        }

        assertSame(failure,
                assertThrows(IllegalStateException.class, () -> PullIterator.finishOwnPass(it)));
        assertEquals(1, chain.closeCount());
    }
}
