// --- about start ---
// desc: Tests close failures and Throwables on a lazy pass: SOURCE_CLOSE_FAILED wrapping,
//       unwrapped unchecked failures, suppressed close failures, one close per callback step,
//       finished iterators and the interrupt flag.
// outline: checkedCloseFailureAt*, uncheckedCloseFailure*, predicateThenClose*,
//          sameInstanceNotSuppressed, everyCallbackStep, iteratorFinished*, interrupt*,
//          failingIteratorAtStart, changedArrayListSource, stackOverflowInADeepMapChain
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.ThrowingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableCloseFailureTest {

    private static final List<Integer> FOUR = List.of(1, 2, 3, 4);
    private static final int FAILING_ITEM = 2;
    private static final int DEEP_CHAIN = 50_000;

    @BeforeEach
    @AfterEach
    void clearInterruptFlag() {
        Thread.interrupted();
    }

    private static void raise(Throwable failure) {
        if (failure instanceof Error error) {
            throw error;
        }
        throw (RuntimeException) failure;
    }

    private static void assertWrapped(Throwable thrown, IOException cause) {
        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertEquals(ErrorKind.ENVIRONMENT, error.errorCode().kind());
        assertSame(cause, error.getCause());
    }

    // ---- checked close() failure becomes SOURCE_CLOSE_FAILED ----

    @Test
    void checkedCloseFailureAtTakeStopBecomesSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).take(2).toList());

        assertWrapped(thrown, cause);
        assertEquals(2, seen.size());
        assertEquals(List.of(1, 2), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void checkedCloseFailureAtTakeWhileStopBecomesSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add)
                        .takeWhile(x -> x < 3).toList());

        assertWrapped(thrown, cause);
        assertEquals(3, seen.size());
        assertEquals(List.of(1, 2, 3), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void checkedCloseFailureAtTakeUntilStopBecomesSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add)
                        .takeUntil(x -> x == 3).toList());

        assertWrapped(thrown, cause);
        assertEquals(3, seen.size());
        assertEquals(List.of(1, 2, 3), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void checkedCloseFailureAtSourceEndBecomesSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).toList());

        assertWrapped(thrown, cause);
        assertEquals(4, seen.size());
        assertEquals(FOUR, seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void checkedCloseFailureAtFindFirstBecomesSourceCloseFailed() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).findFirst());

        assertWrapped(thrown, cause);
        assertEquals(1, seen.size());
        assertEquals(List.of(1), seen);
        assertEquals(1, source.closeCount());
    }

    // ---- unchecked and Error close() failures come out as the same object ----

    @Test
    void uncheckedCloseFailureAtSourceEndComesOutUnwrapped() {
        IllegalStateException failure = new IllegalStateException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, failure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).toList());

        assertSame(failure, thrown);
        assertEquals(4, seen.size());
        assertEquals(FOUR, seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void uncheckedCloseFailureAtTakeStopComesOutUnwrapped() {
        IllegalStateException failure = new IllegalStateException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, failure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).take(2).toList());

        assertSame(failure, thrown);
        assertEquals(2, seen.size());
        assertEquals(List.of(1, 2), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void errorCloseFailureAtSourceEndComesOutUnwrapped() {
        AssertionError failure = new AssertionError("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, failure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).toList());

        assertSame(failure, thrown);
        assertEquals(4, seen.size());
        assertEquals(FOUR, seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void errorCloseFailureAtFindFirstComesOutUnwrapped() {
        AssertionError failure = new AssertionError("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, failure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).tapEach(seen::add).findFirst());

        assertSame(failure, thrown);
        assertEquals(1, seen.size());
        assertEquals(List.of(1), seen);
        assertEquals(1, source.closeCount());
    }

    // ---- a callback failure wins; the close failure is suppressed ----

    @Test
    void predicateFailureThenCheckedCloseFailureKeepsPredicateExceptionWithSuppressed() {
        IOException closeFailure = new IOException("close failed");
        IllegalArgumentException failure = new IllegalArgumentException("predicate");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).filter(x -> {
                    seen.add(x);
                    if (x == FAILING_ITEM) {
                        raise(failure);
                    }
                    return true;
                }).toList());

        assertSame(failure, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertEquals(List.of(1, 2), seen);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
        assertEquals(1, source.closeCount());
    }

    @Test
    void errorFromPredicateThenUncheckedCloseFailureSuppressesTheCloseFailure() {
        IllegalStateException closeFailure = new IllegalStateException("close failed");
        AssertionError failure = new AssertionError("predicate");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).filter(x -> {
                    seen.add(x);
                    if (x == FAILING_ITEM) {
                        raise(failure);
                    }
                    return true;
                }).toList());

        assertSame(failure, thrown);
        assertEquals(List.of(1, 2), seen);
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
        assertEquals(1, source.closeCount());
    }

    @Test
    void closeFailureThatIsThePrimaryInstanceIsNotSuppressedIntoItself() {
        IllegalStateException same = new IllegalStateException("same instance");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, same);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).filter(x -> {
                    seen.add(x);
                    if (x == FAILING_ITEM) {
                        raise(same);
                    }
                    return true;
                }).toList());

        assertSame(same, thrown);
        assertEquals(List.of(1, 2), seen);
        assertEquals(0, thrown.getSuppressed().length);
        assertEquals(1, source.closeCount());
    }

    // ---- every callback step closes once and rethrows ----

    @FunctionalInterface
    private interface Step {
        LazyEnumerable<Integer> apply(LazyEnumerable<Integer> base, List<Integer> seen,
                Throwable failure);
    }

    private static final class RaisingIterable implements Iterable<Integer> {

        private final Throwable failure;

        RaisingIterable(Throwable failure) {
            this.failure = failure;
        }

        @Override
        public Iterator<Integer> iterator() {
            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    return true;
                }

                @Override
                public Integer next() {
                    raise(failure);
                    return null;
                }
            };
        }
    }

    private static boolean visit(int x, List<Integer> seen, Throwable failure, boolean result) {
        seen.add(x);
        if (x == FAILING_ITEM) {
            raise(failure);
        }
        return result;
    }

    private static List<Object[]> steps() {
        List<Object[]> steps = new ArrayList<>();
        steps.add(new Object[] {"filter",
                (Step) (b, s, f) -> b.filter(x -> visit(x, s, f, true))});
        steps.add(new Object[] {"reject",
                (Step) (b, s, f) -> b.reject(x -> visit(x, s, f, false))});
        steps.add(new Object[] {"map", (Step) (b, s, f) -> b.map(x -> {
            visit(x, s, f, true);
            return x;
        })});
        steps.add(new Object[] {"flatMap mapper", (Step) (b, s, f) -> b.flatMap(x -> {
            visit(x, s, f, true);
            return List.of(x);
        })});
        steps.add(new Object[] {"flatMap inner iterator", (Step) (b, s, f) -> b.flatMap(x -> {
            s.add(x);
            Iterable<Integer> inner = x == FAILING_ITEM
                    ? new RaisingIterable(f) : List.of(x);
            return inner;
        })});
        steps.add(new Object[] {"tapEach",
                (Step) (b, s, f) -> b.tapEach(x -> visit(x, s, f, true))});
        steps.add(new Object[] {"takeWhile",
                (Step) (b, s, f) -> b.takeWhile(x -> visit(x, s, f, true))});
        steps.add(new Object[] {"takeUntil",
                (Step) (b, s, f) -> b.takeUntil(x -> visit(x, s, f, false))});
        steps.add(new Object[] {"skipWhile",
                (Step) (b, s, f) -> b.skipWhile(x -> visit(x, s, f, true))});
        steps.add(new Object[] {"skipUntil",
                (Step) (b, s, f) -> b.skipUntil(x -> visit(x, s, f, false))});
        return steps;
    }

    private static List<Object[]> failures() {
        List<Object[]> failures = new ArrayList<>();
        failures.add(new Object[] {"RuntimeException",
                (Supplier<Throwable>) () -> new IllegalArgumentException("callback")});
        failures.add(new Object[] {"AssertionError",
                (Supplier<Throwable>) () -> new AssertionError("callback")});
        failures.add(new Object[] {"StackOverflowError",
                (Supplier<Throwable>) () -> new StackOverflowError("callback")});
        return failures;
    }

    @SuppressWarnings("unchecked")
    @TestFactory
    Stream<DynamicTest> everyCallbackStepClosesOnceAndRethrowsEveryThrowable() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Object[] step : steps()) {
            for (Object[] failureCase : failures()) {
                String name = step[0] + " throws " + failureCase[0];
                tests.add(dynamicTest(name, () -> closesOnceAndRethrows(
                        (Step) step[1], ((Supplier<Throwable>) failureCase[1]).get())));
            }
        }
        assertEquals(30, tests.size());
        return tests.stream();
    }

    private static void closesOnceAndRethrows(Step step, Throwable failure) {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);
        List<Integer> seen = new ArrayList<>();

        Throwable thrown = assertThrows(Throwable.class,
                () -> step.apply(LazyEnumerable.from(source), seen, failure).toList());

        assertSame(failure, thrown);
        assertEquals(2, seen.size());
        assertEquals(List.of(1, 2), seen);
        assertEquals(0, thrown.getSuppressed().length);
        assertEquals(1, source.closeCount());
    }

    // ---- the iterator is finished after a Throwable ----

    private static void drain(Iterator<Integer> iterator) {
        while (iterator.hasNext()) {
            iterator.next();
        }
    }

    @Test
    void iteratorIsFinishedAfterACallbackThrowable() {
        AssertionError failure = new AssertionError("callback");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);
        List<Integer> seen = new ArrayList<>();
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .filter(x -> visit(x, seen, failure, true)).iterator();

        Throwable thrown = assertThrows(Throwable.class, () -> drain(iterator));

        assertSame(failure, thrown);
        assertEquals(2, seen.size());
        assertEquals(List.of(1, 2), seen);
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertEquals(List.of(1, 2), seen);
        assertEquals(1, source.closeCount());
    }

    @Test
    void iteratorIsFinishedAfterAStackOverflowFromACallback() {
        StackOverflowError failure = new StackOverflowError("callback");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);
        List<Integer> seen = new ArrayList<>();
        Iterator<Integer> iterator = LazyEnumerable.from(source)
                .map(x -> {
                    visit(x, seen, failure, true);
                    return x;
                }).iterator();

        Throwable thrown = assertThrows(Throwable.class, () -> drain(iterator));

        assertSame(failure, thrown);
        assertEquals(List.of(1, 2), seen);
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertEquals(2, seen.size());
        assertEquals(1, source.closeCount());
    }

    @Test
    void iteratorIsFinishedAfterACloseFailureAtSourceEnd() {
        IOException cause = new IOException("close failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();
        Iterator<Integer> iterator = LazyEnumerable.from(source).tapEach(seen::add).iterator();

        Throwable thrown = assertThrows(Throwable.class, () -> drain(iterator));

        assertWrapped(thrown, cause);
        assertEquals(4, seen.size());
        assertEquals(FOUR, seen);
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertEquals(1, source.closeCount());
    }

    // ---- the interrupt flag survives an InterruptedException from close() ----

    @Test
    void interruptedCloseOnTheWrapPathRestoresTheInterruptFlag() {
        InterruptedException cause = new InterruptedException("interrupted");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, cause);
        List<Integer> seen = new ArrayList<>();

        try {
            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source).tapEach(seen::add).toList());

            DiwanCollectionsSourceCloseFailedException error =
                    assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
            assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
            assertSame(cause, error.getCause());
            assertEquals(4, seen.size());
            assertEquals(FOUR, seen);
            assertEquals(1, source.closeCount());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void interruptedCloseOnTheSuppressPathRestoresTheInterruptFlag() {
        InterruptedException closeFailure = new InterruptedException("interrupted");
        IllegalArgumentException failure = new IllegalArgumentException("predicate");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR, closeFailure);
        List<Integer> seen = new ArrayList<>();

        try {
            Throwable thrown = assertThrows(Throwable.class,
                    () -> LazyEnumerable.from(source)
                            .filter(x -> visit(x, seen, failure, true)).toList());

            assertSame(failure, thrown);
            assertEquals(List.of(1, 2), seen);
            assertEquals(1, thrown.getSuppressed().length);
            assertSame(closeFailure, thrown.getSuppressed()[0]);
            assertEquals(1, source.closeCount());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    // ---- a failing iterator() at the start of a pass opens nothing to close ----

    @Test
    void failingIteratorAtPassStartRethrowsTheSameInstanceAndClosesNothing() {
        IllegalStateException failure = new IllegalStateException("no iterator");
        CloseCountingSource<Integer> source =
                CloseCountingSource.failingIterator(FOUR, failure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).map(x -> x + 1).toList());

        assertSame(failure, thrown);
        assertEquals(0, source.closeCount());
    }

    @Test
    void failingIteratorOfANonClosableSourceComesOutUnwrapped() {
        AssertionError failure = new AssertionError("no iterator");
        ThrowingSource<Integer> source = new ThrowingSource<>(failure);

        Throwable thrown = assertThrows(Throwable.class,
                () -> LazyEnumerable.from(source).count());

        assertSame(failure, thrown);
        assertEquals(0, thrown.getSuppressed().length);
    }

    // ---- a source changed during a pass fails as the source fails ----

    private static final class ClosingList extends ArrayList<Integer> implements AutoCloseable {

        private static final long serialVersionUID = 1L;

        private transient int closeCount;

        ClosingList(List<Integer> items) {
            super(items);
        }

        @Override
        public void close() {
            closeCount++;
        }
    }

    @Test
    void stackOverflowInADeepMapChainStillClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(FOUR);
        LazyEnumerable<Integer> chain = LazyEnumerable.from(source);
        for (int i = 0; i < DEEP_CHAIN; i++) {
            chain = chain.map(x -> x);
        }
        LazyEnumerable<Integer> deep = chain;

        assertThrows(StackOverflowError.class, deep::toList);

        // The overflow can come while the chain opens, before the source is started; a source
        // that was started is closed exactly once, one that was not is left to its owner.
        assertEquals(source.iteratorCalls(), source.closeCount());
        assertTrue(source.closeCount() <= 1);
    }

    @Test
    void arrayListChangedDuringAPassFailsAsTheListFailsAndClosesOnce() {
        ClosingList source = new ClosingList(List.of(1, 2, 3));
        Iterator<Integer> iterator = LazyEnumerable.from(source).iterator();

        assertTrue(iterator.hasNext());
        assertEquals(1, iterator.next());
        source.add(4);
        assertThrows(ConcurrentModificationException.class, () -> drain(iterator));

        assertEquals(1, source.closeCount);
        assertFalse(iterator.hasNext());
        assertDoesNotThrow(iterator::hasNext);
    }
}
