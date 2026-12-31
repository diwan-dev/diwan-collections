// --- about start ---
// desc: Tests the pass guard: one close per pass, checked wrapping, suppression, interrupt flag
//   and child passes.
// outline: close once, wrap checked, pass-through, suppressed, same instance, interrupt flag on
//   both paths, null closeable, two children with one throwing, release, started flag,
//   child adopted after the source closed, stack overflow in close retried once, split owns
//   the moved closeable, null closeable split, child and split failing, split closed once,
//   nested split order, split failure suppressed after a failure, split error rethrown,
//   terminal mode stores and takePending clears, first stored primary, holder shared with
//   open and later children and splits, stored failure suppressed on the primary, not on
//   itself, no storing outside terminal mode, throwCloseFailure, suppressed cap with a dropped
//   note, split close retried after a stack overflow
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @Test
    void splitOwnsTheMovedCloseableAndTheOuterGuardClosesNothingOfItsOwn() {
        CloseCountingSource<String> own = source(null);
        PassGuard outer = started(own);
        PassGuard split = outer.splitOff();
        split.markStarted();

        outer.closeAtStop();

        assertEquals(1, own.closeCount());
        assertEquals(1, outer.splitCount());
    }

    @Test
    void splitOffOfAGuardWithoutACloseableMovesNothingToClose() {
        PassGuard outer = started(null);
        PassGuard split = outer.splitOff();
        split.markStarted();

        assertDoesNotThrow(outer::closeAtStop);
        assertEquals(1, outer.splitCount());
    }

    @Test
    void childAndSplitBothFailingAreClosedOnceAndTheFirstFailureIsPrimary() {
        IllegalStateException childFailure = new IllegalStateException("child");
        IllegalArgumentException splitFailure = new IllegalArgumentException("split");
        CloseCountingSource<String> childSource = source(childFailure);
        CloseCountingSource<String> splitSource = source(splitFailure);
        PassGuard outer = started(null);
        outer.adopt(child(started(childSource)));
        outer.addSplit(started(splitSource));

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, outer::closeAtStop);

        assertSame(childFailure, thrown);
        assertEquals(List.of(splitFailure), List.of(thrown.getSuppressed()));
        assertEquals(1, childSource.closeCount());
        assertEquals(1, splitSource.closeCount());
    }

    @Test
    void splitClosedByItsOwnEndIsNotClosedAgainByTheOuterStop() {
        CloseCountingSource<String> own = source(null);
        PassGuard outer = started(own);
        PassGuard split = outer.splitOff();
        split.markStarted();

        split.closeAtStop();
        outer.closeAtStop();

        assertEquals(1, own.closeCount());
    }

    @Test
    void nestedSplitsCloseInOrderChildrenSplitsSource() {
        StringBuilder order = new StringBuilder();
        PassGuard outer = started(() -> order.append("outer;"));
        PassGuard middle = started(() -> order.append("middle;"));
        PassGuard inner = started(() -> order.append("inner;"));
        outer.addSplit(middle);
        middle.addSplit(inner);
        outer.adopt(child(started(() -> order.append("outerChild;"))));
        middle.adopt(child(started(() -> order.append("middleChild;"))));
        inner.adopt(child(started(() -> order.append("innerChild;"))));

        outer.closeAtStop();

        assertEquals("outerChild;middleChild;innerChild;inner;middle;outer;", order.toString());
    }

    @Test
    void closeAfterFailureSuppressesAFailingSplitOnThePrimaryAndNeverThrows() {
        IOException splitFailure = new IOException("split");
        CloseCountingSource<String> splitSource = source(splitFailure);
        PassGuard outer = started(null);
        outer.addSplit(started(splitSource));
        IllegalStateException primary = new IllegalStateException("callback");

        assertDoesNotThrow(() -> outer.closeAfterFailure(primary));

        assertEquals(List.of(splitFailure), List.of(primary.getSuppressed()));
        assertEquals(1, splitSource.closeCount());
    }

    @Test
    void errorFromASplitIsRethrownAsTheSameObject() {
        AssertionError failure = new AssertionError("split");
        PassGuard outer = started(null);
        outer.addSplit(started(source(failure)));

        AssertionError thrown = assertThrows(AssertionError.class, outer::closeAtStop);

        assertSame(failure, thrown);
    }

    @Test
    void terminalModeStoresTheCloseFailureAndTakePendingReturnsItOnce() {
        IOException failure = new IOException("close");
        CloseCountingSource<String> source = source(failure);
        PassGuard guard = started(source);
        guard.enterTerminalMode();

        assertDoesNotThrow(guard::closeAtStop);

        assertEquals(1, source.closeCount());
        assertSame(failure, guard.takePending());
        assertNull(guard.takePending());
    }

    @Test
    void terminalModeKeepsTheFirstStoredFailurePrimaryAndSuppressesTheSecond() {
        IllegalStateException first = new IllegalStateException("first");
        IllegalArgumentException second = new IllegalArgumentException("second");
        PassGuard outer = started(null);
        outer.enterTerminalMode();
        outer.adopt(child(started(source(first))));
        outer.closeAtStop();
        outer.adopt(child(started(source(second))));
        outer.closeAtStop();

        Throwable stored = outer.takePending();

        assertSame(first, stored);
        assertEquals(List.of(second), List.of(stored.getSuppressed()));
    }

    @Test
    void childAndSplitOpenBeforeTerminalModeShareTheHolder() {
        IllegalStateException childFailure = new IllegalStateException("child");
        IllegalArgumentException splitFailure = new IllegalArgumentException("split");
        PassGuard childGuard = started(source(childFailure));
        PassGuard splitGuard = started(source(splitFailure));
        PassGuard outer = started(null);
        outer.adopt(child(childGuard));
        outer.addSplit(splitGuard);

        outer.enterTerminalMode();
        childGuard.closeAtStop();
        splitGuard.closeAtStop();

        Throwable stored = outer.takePending();
        assertSame(childFailure, stored);
        assertEquals(List.of(splitFailure), List.of(stored.getSuppressed()));
        assertNull(childGuard.takePending());
    }

    @Test
    void splitAddedAfterTerminalModeInheritsIt() {
        IllegalStateException failure = new IllegalStateException("split");
        PassGuard outer = started(null);
        outer.enterTerminalMode();
        PassGuard added = started(source(failure));
        outer.addSplit(added);

        assertDoesNotThrow(added::closeAtStop);

        assertSame(failure, outer.takePending());
    }

    @Test
    void splitOffAfterTerminalModeInheritsIt() {
        IllegalStateException failure = new IllegalStateException("moved");
        PassGuard outer = started(source(failure));
        outer.enterTerminalMode();

        assertDoesNotThrow(outer::closeAtStop);

        assertSame(failure, outer.takePending());
        PassGuard split = outer.splitOff();
        assertDoesNotThrow(split::closeAtStop);
        assertNull(split.takePending());
    }

    @Test
    void closeAfterFailureInTerminalModeSuppressesTheStoredFailureOnThePrimary() {
        IOException stored = new IOException("stored");
        PassGuard outer = started(null);
        outer.enterTerminalMode();
        outer.addSplit(started(source(stored)));
        IllegalArgumentException primary = new IllegalArgumentException("primary");

        outer.closeAfterFailure(primary);

        assertEquals(List.of(stored), List.of(primary.getSuppressed()));
        assertNull(outer.takePending());
    }

    @Test
    void closeAfterFailureDoesNotSuppressThePrimaryOnItself() {
        IllegalArgumentException primary = new IllegalArgumentException("same");
        PassGuard outer = started(source(primary));
        outer.enterTerminalMode();
        outer.closeAtStop();

        outer.closeAfterFailure(primary);

        assertEquals(0, primary.getSuppressed().length);
    }

    @Test
    void closeAtStopOutsideTerminalModeStillThrowsAndStoresNothing() {
        IllegalStateException failure = new IllegalStateException("close");
        PassGuard guard = started(source(failure));

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, guard::closeAtStop);

        assertSame(failure, thrown);
        assertNull(guard.takePending());
    }

    @Test
    void throwCloseFailureWrapsCheckedAndRethrowsUncheckedAndErrors() {
        IOException checked = new IOException("checked");
        AssertionError error = new AssertionError("error");

        DiwanCollectionsSourceCloseFailedException wrapped = assertThrows(
                DiwanCollectionsSourceCloseFailedException.class,
                () -> PassGuard.throwCloseFailure(checked));

        assertSame(checked, wrapped.getCause());
        assertSame(error, assertThrows(AssertionError.class,
                () -> PassGuard.throwCloseFailure(error)));
    }

    @Test
    void terminalModeKeepsSixteenSuppressedAndAddsOneNoteForTheDroppedOnes() {
        PassGuard outer = started(null);
        outer.enterTerminalMode();
        IllegalStateException first = new IllegalStateException("close 0");
        PassGuard firstSplit = started(source(first));
        outer.addSplit(firstSplit);
        firstSplit.closeAtStop();
        for (int i = 1; i < 20; i++) {
            PassGuard split = started(source(new IllegalStateException("close " + i)));
            outer.addSplit(split);
            split.closeAtStop();
        }

        Throwable taken = outer.takePending();

        assertSame(first, taken);
        Throwable[] suppressed = taken.getSuppressed();
        assertEquals(17, suppressed.length);
        assertEquals("close 16", suppressed[15].getMessage());
        assertTrue(suppressed[16].getMessage().contains("3"));
        assertNull(outer.takePending());
    }

    @Test
    void terminalModeAddsNoNoteWhenNoFailureWasDropped() {
        PassGuard outer = started(null);
        outer.enterTerminalMode();
        for (int i = 0; i < 17; i++) {
            PassGuard split = started(source(new IllegalStateException("close " + i)));
            outer.addSplit(split);
            split.closeAtStop();
        }

        assertEquals(16, outer.takePending().getSuppressed().length);
    }

    @Test
    void splitWhoseSourceCloseOverflowedIsClosedAgainOnALaterCloseOfTheParent() {
        RetryAfterOverflow retry = new RetryAfterOverflow();
        PassGuard outer = started(null);
        outer.addSplit(started(retry));

        assertThrows(StackOverflowError.class, outer::closeAtStop);
        outer.closeAtStop();
        outer.closeAtStop();

        assertEquals(2, retry.attempts);
        assertEquals(1, retry.successes);
    }

    @Test
    void checkedFailureFromASplitIsWrappedAsSourceCloseFailed() {
        IOException failure = new IOException("split");
        PassGuard outer = started(null);
        outer.addSplit(started(source(failure)));

        DiwanCollectionsSourceCloseFailedException thrown = assertThrows(
                DiwanCollectionsSourceCloseFailedException.class, outer::closeAtStop);

        assertSame(failure, thrown.getCause());
    }
}
