// --- about start ---
// desc: Tests the pass guard: one close per pass, checked wrapping, suppression, interrupt flag
//   and child passes.
// outline: close once, wrap checked, pass-through, suppressed, same instance, interrupt flag on
//   both paths, null closeable, two children with one throwing, release, started flag,
//   child adopted after the source closed, stack overflow in close retried once
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PassGuardTest {

    @AfterEach
    void clearInterruptFlag() {
        Thread.interrupted();
    }

    private static PassGuard started(AutoCloseable closeableOrNull) {
        PassGuard guard = new PassGuard(closeableOrNull);
        guard.markStarted();
        return guard;
    }

    private static CloseCountingSource<String> source(Throwable closeFailure) {
        return new CloseCountingSource<>(List.of("a"), closeFailure);
    }

    private static PullIterator<String> child(PassGuard childGuard) {
        return new PullIterator<>(childGuard) {
            @Override
            boolean advance() {
                return false;
            }
        };
    }

    @Test
    void closeAtStopClosesTheSourceOnceAndIgnoresALaterCall() {
        CloseCountingSource<String> source = source(null);
        PassGuard guard = started(source);

        guard.closeAtStop();
        guard.closeAtStop();
        guard.closeAfterFailure(new IllegalStateException());

        assertEquals(1, source.closeCount());
    }

    @Test
    void closedFlagIsSetBeforeCloseRunsSoAFailedCloseIsNotRepeated() {
        CloseCountingSource<String> source = source(new IllegalStateException("boom"));
        PassGuard guard = started(source);

        assertThrows(IllegalStateException.class, guard::closeAtStop);
        guard.closeAtStop();

        assertEquals(1, source.closeCount());
    }

    @Test
    void checkedCloseFailureBecomesSourceCloseFailedWithTheCause() {
        IOException cause = new IOException("disk");
        PassGuard guard = started(source(cause));

        DiwanCollectionsSourceCloseFailedException thrown = assertThrows(
                DiwanCollectionsSourceCloseFailedException.class, guard::closeAtStop);

        assertSame(cause, thrown.getCause());
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, thrown.errorCode());
        assertTrue(thrown instanceof DiwanCollectionsException);
    }

    @Test
    void runtimeExceptionFromCloseIsRethrownUnchanged() {
        IllegalStateException failure = new IllegalStateException("boom");
        PassGuard guard = started(source(failure));

        assertSame(failure, assertThrows(IllegalStateException.class, guard::closeAtStop));
    }

    @Test
    void errorFromCloseIsRethrownUnchanged() {
        AssertionError failure = new AssertionError("boom");
        PassGuard guard = started(source(failure));

        assertSame(failure, assertThrows(AssertionError.class, guard::closeAtStop));
    }

    @Test
    void closeFailureDuringAnotherThrowableIsSuppressedAndNotWrapped() {
        IOException closeFailure = new IOException("disk");
        CloseCountingSource<String> source = source(closeFailure);
        PassGuard guard = started(source);
        IllegalArgumentException primary = new IllegalArgumentException("callback");

        guard.closeAfterFailure(primary);

        assertEquals(1, source.closeCount());
        assertEquals(List.of(closeFailure), List.of(primary.getSuppressed()));
    }

    @Test
    void closeFailureThatIsThePrimaryInstanceIsNotAddedAsSuppressed() {
        IllegalStateException same = new IllegalStateException("same");
        PassGuard guard = started(source(same));

        guard.closeAfterFailure(same);

        assertEquals(0, same.getSuppressed().length);
    }

    @Test
    void closeAfterFailureNeverThrowsWhenCloseThrowsAnError() {
        PassGuard guard = started(source(new AssertionError("close")));
        RuntimeException primary = new RuntimeException("callback");

        guard.closeAfterFailure(primary);

        assertEquals(1, primary.getSuppressed().length);
    }

    @Test
    void interruptedCloseRestoresTheFlagAtStop() {
        PassGuard guard = started(() -> {
            throw new InterruptedException("stop");
        });

        assertThrows(DiwanCollectionsSourceCloseFailedException.class, guard::closeAtStop);

        assertTrue(Thread.currentThread().isInterrupted());
    }

    @Test
    void interruptedCloseRestoresTheFlagAfterAFailure() {
        InterruptedException closeFailure = new InterruptedException("stop");
        PassGuard guard = started(() -> {
            throw closeFailure;
        });
        RuntimeException primary = new RuntimeException("callback");

        guard.closeAfterFailure(primary);

        assertTrue(Thread.currentThread().isInterrupted());
        assertEquals(List.of(closeFailure), List.of(primary.getSuppressed()));
    }

    @Test
    void cleanCloseLeavesTheInterruptFlagAlone() {
        started(source(null)).closeAtStop();

        assertFalse(Thread.currentThread().isInterrupted());
    }

    @Test
    void nullCloseableEndsThePassWithoutAnyClose() {
        PassGuard guard = started(null);

        assertDoesNotThrow(guard::closeAtStop);
        assertDoesNotThrow(guard::closeAtStop);
    }

    @Test
    void nullCloseableStillClosesTheChildren() {
        CloseCountingSource<String> childSource = source(null);
        PassGuard guard = started(null);
        guard.adopt(child(started(childSource)));

        guard.closeAtStop();

        assertEquals(1, childSource.closeCount());
        assertEquals(0, guard.childCount());
    }

    @Test
    void childrenAreClosedBeforeTheOwnSource() {
        StringBuilder order = new StringBuilder();
        PassGuard guard = started(() -> order.append("own"));
        guard.adopt(child(started(() -> order.append("child,"))));

        guard.closeAtStop();

        assertEquals("child,own", order.toString());
    }

    @Test
    void childWithoutACloseableKeepsItsSourceOpenWhileTheParentCloses() {
        CloseCountingSource<String> own = source(null);
        PassGuard guard = started(own);
        guard.adopt(child(started(null)));

        guard.closeAtStop();

        assertEquals(1, own.closeCount());
    }

    @Test
    void throwingChildDoesNotStopTheOtherChildOrTheOwnSource() {
        IllegalStateException childFailure = new IllegalStateException("child");
        IOException ownFailure = new IOException("own");
        CloseCountingSource<String> bad = source(childFailure);
        CloseCountingSource<String> good = source(null);
        CloseCountingSource<String> own = source(ownFailure);
        PassGuard guard = started(own);
        guard.adopt(child(started(bad)));
        guard.adopt(child(started(good)));

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, guard::closeAtStop);

        assertSame(childFailure, thrown);
        assertEquals(1, bad.closeCount());
        assertEquals(1, good.closeCount());
        assertEquals(1, own.closeCount());
        assertEquals(List.of(ownFailure), List.of(thrown.getSuppressed()));
    }

    @Test
    void throwingChildErrorStillClosesTheOwnSourceAfterAFailure() {
        AssertionError childFailure = new AssertionError("child");
        CloseCountingSource<String> own = source(null);
        PassGuard guard = started(own);
        guard.adopt(child(started(source(childFailure))));
        RuntimeException primary = new RuntimeException("callback");

        guard.closeAfterFailure(primary);

        assertEquals(1, own.closeCount());
        assertEquals(List.of(childFailure), List.of(primary.getSuppressed()));
    }

    @Test
    void releasedChildIsNotClosedAndLeavesNoReference() {
        CloseCountingSource<String> childSource = source(null);
        PassGuard guard = started(null);
        PullIterator<String> child = child(started(childSource));
        guard.adopt(child);
        assertEquals(1, guard.childCount());

        guard.release(child);
        guard.closeAtStop();

        assertEquals(0, guard.childCount());
        assertEquals(0, childSource.closeCount());
    }

    @Test
    void closeAtStopBeforeStartClosesNothingAndStaysANoOp() {
        CloseCountingSource<String> source = source(null);
        PassGuard guard = new PassGuard(source);

        guard.closeAtStop();
        guard.markStarted();
        guard.closeAtStop();

        assertEquals(0, source.closeCount());
    }

    @Test
    void closeAtStopAfterStartClosesTheSourceOnce() {
        CloseCountingSource<String> source = source(null);
        PassGuard guard = new PassGuard(source);

        guard.markStarted();
        guard.closeAtStop();
        guard.closeAtStop();

        assertEquals(1, source.closeCount());
    }

    @Test
    void closeAfterFailureBeforeStartClosesNothingAndKeepsThePrimaryUnchanged() {
        CloseCountingSource<String> source = source(null);
        PassGuard guard = new PassGuard(source);
        IllegalStateException primary = new IllegalStateException("boom");

        guard.closeAfterFailure(primary);

        assertEquals(0, source.closeCount());
        assertEquals(0, primary.getSuppressed().length);
    }

    @Test
    void childAdoptedAfterTheSourceClosedIsEndedOnTheNextCloseAtStop() {
        CloseCountingSource<String> own = source(null);
        CloseCountingSource<String> childSource = source(null);
        PassGuard guard = started(own);
        guard.closeAtStop();
        guard.adopt(child(started(childSource)));

        guard.closeAtStop();
        guard.closeAtStop();

        assertEquals(1, childSource.closeCount());
        assertEquals(1, own.closeCount());
        assertEquals(0, guard.childCount());
    }

    @Test
    void stackOverflowFromCloseLeavesTheSourceForARetryFromAShallowerFrame() {
        RetryAfterOverflow source = new RetryAfterOverflow();
        PassGuard guard = started(source);
        IllegalStateException primary = new IllegalStateException("primary");

        guard.closeAfterFailure(primary);
        guard.closeAfterFailure(primary);
        guard.closeAfterFailure(primary);

        assertEquals(2, source.attempts);
        assertEquals(1, source.successes);
        assertEquals(1, primary.getSuppressed().length);
        assertTrue(primary.getSuppressed()[0] instanceof StackOverflowError);
    }

    /** A source whose first close throws a StackOverflowError and whose second succeeds. */
    private static final class RetryAfterOverflow implements AutoCloseable {
        int attempts;
        int successes;

        @Override
        public void close() {
            attempts++;
            if (attempts == 1) {
                throw new StackOverflowError("deep");
            }
            successes++;
        }
    }

    @Test
    void childAdoptedAfterTheSourceClosedIsEndedOnCloseAfterFailure() {
        CloseCountingSource<String> own = source(null);
        IllegalStateException childFailure = new IllegalStateException("child");
        PassGuard guard = started(own);
        guard.closeAtStop();
        guard.adopt(child(started(source(childFailure))));
        IllegalArgumentException primary = new IllegalArgumentException("primary");

        guard.closeAfterFailure(primary);

        assertEquals(1, own.closeCount());
        assertEquals(List.of(childFailure), List.of(primary.getSuppressed()));
    }
}
