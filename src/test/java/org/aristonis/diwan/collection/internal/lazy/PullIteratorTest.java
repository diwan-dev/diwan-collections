// --- about start ---
// desc: Tests the iterator protocol, null elements, remove, finished state and close of
//   PullIterator, the close at the end of a pass, and terminal mode with finishOwnPass.
// outline: PullIteratorTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.junit.jupiter.api.Test;

/** Tests {@link PullIterator} through a test-local subclass. */
class PullIteratorTest {

    private static final class ListIterator extends PullIterator<String> {

        private final List<String> items;
        private final RuntimeException failAtEnd;
        private int index;
        private int pulls;

        ListIterator(PassGuard guard, List<String> items, RuntimeException failAtEnd) {
            super(guard);
            this.items = items;
            this.failAtEnd = failAtEnd;
        }

        @Override
        boolean advance() {
            pulls++;
            if (index < items.size()) {
                setNext(items.get(index++));
                return true;
            }
            if (failAtEnd != null) {
                throw failAtEnd;
            }
            return false;
        }
    }

    private static ListIterator over(PassGuard guard, String... items) {
        return new ListIterator(guard, Arrays.asList(items), null);
    }

    private static PassGuard plainGuard() {
        return new PassGuard(null);
    }

    @Test
    void hasNextCalledTwicePullsOneElement() {
        ListIterator it = over(plainGuard(), "a", "b");

        assertTrue(it.hasNext());
        assertTrue(it.hasNext());

        assertEquals(1, it.pulls);
        assertEquals("a", it.next());
        assertEquals(1, it.pulls);
    }

    @Test
    void nextWorksWithoutHasNext() {
        ListIterator it = over(plainGuard(), "a", "b");

        assertEquals("a", it.next());
        assertEquals("b", it.next());
    }

    @Test
    void nextAfterTheEndThrowsNoSuchElementException() {
        ListIterator it = over(plainGuard(), "a");
        it.next();

        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test
    void nullElementIsAValueNotTheEnd() {
        ListIterator it = over(plainGuard(), "a", null, "c");

        assertEquals("a", it.next());
        assertTrue(it.hasNext());
        assertNull(it.next());
        assertEquals("c", it.next());
        assertFalse(it.hasNext());
    }

    @Test
    void removeThrowsUnsupportedOperationException() {
        ListIterator it = over(plainGuard(), "a");
        it.next();

        assertThrows(UnsupportedOperationException.class, it::remove);
    }

    @Test
    void throwableFromAdvanceIsRethrownAndIteratorIsFinished() {
        IllegalStateException boom = new IllegalStateException("boom");
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        ListIterator it = new ListIterator(guard, List.of("a"), boom);
        it.next();

        assertSame(boom, assertThrows(IllegalStateException.class, it::hasNext));

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test
    void failureEndsThePassAndAddsCloseFailureAsSuppressed() {
        IllegalStateException boom = new IllegalStateException("boom");
        IllegalArgumentException closeFailure = new IllegalArgumentException("close");
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(() -> {
            closes.incrementAndGet();
            throw closeFailure;
        });
        guard.markStarted();
        ListIterator it = new ListIterator(guard, List.of(), boom);

        assertSame(boom, assertThrows(IllegalStateException.class, it::hasNext));

        assertEquals(1, closes.get());
        assertEquals(1, boom.getSuppressed().length);
        assertSame(closeFailure, boom.getSuppressed()[0]);
    }

    @Test
    void closeEndsThePassOnceAndFinishesTheIterator() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        ListIterator it = over(guard, "a", "b");
        it.next();

        it.close();
        it.close();

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test
    void closeOwnPassEndsOnlyOurIterators() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        ListIterator ours = over(guard, "a");
        Iterator<String> foreign = List.of("x").iterator();

        PullIterator.closeOwnPass(foreign);
        assertTrue(foreign.hasNext());
        assertEquals(0, closes.get());

        PullIterator.closeOwnPass(ours);
        assertEquals(1, closes.get());
        assertFalse(ours.hasNext());
    }

    @Test
    void abortOwnPassEndsOnlyOurIterators() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        ListIterator ours = over(guard, "a");
        Iterator<String> foreign = List.of("x").iterator();
        RuntimeException cause = new RuntimeException("cause");

        PullIterator.abortOwnPass(foreign, cause);
        assertTrue(foreign.hasNext());
        assertEquals(0, closes.get());

        PullIterator.abortOwnPass(ours, cause);
        assertEquals(1, closes.get());
        assertFalse(ours.hasNext());
    }

    @Test
    void endOfAStartedPassClosesTheSourceOnce() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        ListIterator it = over(guard, "a");
        it.next();

        assertFalse(it.hasNext());
        assertFalse(it.hasNext());

        assertEquals(1, closes.get());
    }

    private static ListIterator terminalOver(AutoCloseable source) {
        PassGuard guard = new PassGuard(source);
        guard.markStarted();
        ListIterator it = over(guard, "a");
        PullIterator.enterTerminalMode(it);
        it.next();
        return it;
    }

    @Test
    void terminalModeKeepsTheCloseFailureOutOfHasNextAndFinishThrowsIt() {
        IOException closeFailure = new IOException("close");
        ListIterator it = terminalOver(() -> {
            throw closeFailure;
        });

        assertFalse(it.hasNext());
        DiwanCollectionsSourceCloseFailedException thrown = assertThrows(
                DiwanCollectionsSourceCloseFailedException.class,
                () -> PullIterator.finishOwnPass(it));

        assertSame(closeFailure, thrown.getCause());
    }

    @Test
    void finishOwnPassThrowsAnUncheckedCloseFailureRaw() {
        IllegalStateException closeFailure = new IllegalStateException("close");
        ListIterator it = terminalOver(() -> {
            throw closeFailure;
        });

        assertFalse(it.hasNext());

        assertSame(closeFailure, assertThrows(IllegalStateException.class,
                () -> PullIterator.finishOwnPass(it)));
    }

    @Test
    void finishOwnPassThrowsAnErrorCloseFailureRaw() {
        AssertionError closeFailure = new AssertionError("close");
        ListIterator it = terminalOver(() -> {
            throw closeFailure;
        });

        assertFalse(it.hasNext());

        assertSame(closeFailure, assertThrows(AssertionError.class,
                () -> PullIterator.finishOwnPass(it)));
    }

    @Test
    void withoutTerminalModeTheCloseFailureComesFromHasNext() {
        IllegalStateException closeFailure = new IllegalStateException("close");
        PassGuard guard = new PassGuard(() -> {
            throw closeFailure;
        });
        guard.markStarted();
        ListIterator it = over(guard, "a");
        it.next();

        assertSame(closeFailure, assertThrows(IllegalStateException.class, it::hasNext));
    }

    @Test
    void finishOwnPassWithNothingPendingDoesNotCloseTwice() {
        AtomicInteger closes = new AtomicInteger();
        ListIterator it = terminalOver(closes::incrementAndGet);

        assertFalse(it.hasNext());
        PullIterator.finishOwnPass(it);
        PullIterator.finishOwnPass(it);

        assertEquals(1, closes.get());
        assertFalse(it.hasNext());
    }

    @Test
    void terminalModeAndFinishOnAForeignIteratorDoNothing() {
        Iterator<String> foreign = List.of("x").iterator();

        PullIterator.enterTerminalMode(foreign);
        PullIterator.finishOwnPass(foreign);

        assertTrue(foreign.hasNext());
    }

    @Test
    void guardReturnsTheGuardOfThePass() {
        PassGuard guard = plainGuard();

        assertSame(guard, over(guard).guard());
    }

    @Test
    void endWithoutStartClosesNothing() {
        AtomicInteger closes = new AtomicInteger();
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        ListIterator it = over(guard);

        assertFalse(it.hasNext());

        assertEquals(0, closes.get());
    }
}
