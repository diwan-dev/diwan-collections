// --- about start ---
// desc: Pull iterator of one pass: iterator protocol, finished state, close through the guard.
// outline: PullIterator(guard), advance, setNext, abort, hasNext (closes at the end), next,
//   remove, close, closeOwnPass, abortOwnPass, enterTerminalMode, finishOwnPass, guard
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.NoSuchElementException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;

/**
 * Base of every pull iterator in a lazy chain. A subclass implements {@link #advance()}; this
 * class turns it into the {@link Iterator} protocol.
 *
 * <p>The iterator is in one of three states: not ready, ready (an element waits) or done. A
 * state flag marks the waiting element, never a {@code null} value, so {@code null} is a normal
 * element. {@code hasNext()} pulls at most one element however often it is called, and
 * {@code next()} works without a call to {@code hasNext()}. When {@code advance()} throws, the
 * pass ends through its guard, the iterator is done, and the throwable is rethrown. At the
 * end of the pass, {@code hasNext()} ends the pass through the guard, which closes an opened
 * source once. The iterator never forwards {@code remove()}.
 *
 * <p>The class is not thread-safe; a pass belongs to one thread.
 *
 * @param <T> the element type
 */
abstract class PullIterator<T> implements Iterator<T>, AutoCloseable {

    private enum State { NOT_READY, READY, DONE }

    private final PassGuard guard;
    private State state = State.NOT_READY;
    private boolean hasValue;
    private T value;

    /**
     * Creates the iterator of one pass.
     *
     * @param guard the guard of the pass
     */
    PullIterator(PassGuard guard) {
        this.guard = guard;
    }

    /**
     * Moves to the next element. An implementation calls {@link #setNext} and returns
     * {@code true}, or returns {@code false} at the end.
     *
     * @return {@code true} when {@code setNext} was called, {@code false} at the end
     */
    abstract boolean advance();

    /**
     * Stores the element that {@link #advance()} found.
     *
     * @param element the next element, which may be {@code null}
     */
    final void setNext(T element) {
        value = element;
        hasValue = true;
    }

    /**
     * Ends the pass after a failure: the iterator is done and the guard closes with the failure.
     *
     * @param failure the throwable that stopped the pass
     */
    final void abort(Throwable failure) {
        state = State.DONE;
        clearValue();
        guard.closeAfterFailure(failure);
    }

    @Override
    public final boolean hasNext() {
        if (state == State.READY) {
            return true;
        }
        if (state == State.DONE) {
            return false;
        }
        boolean found;
        try {
            found = advance();
        } catch (Throwable failure) {
            abort(failure);
            throw failure;
        }
        if (found && hasValue) {
            state = State.READY;
            return true;
        }
        state = State.DONE;
        clearValue();
        guard.closeAtStop();
        return false;
    }

    @Override
    public final T next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        T result = value;
        clearValue();
        state = State.NOT_READY;
        return result;
    }

    /**
     * Always refuses; a lazy view is read only.
     *
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void remove() {
        throw new UnsupportedOperationException("remove");
    }

    /**
     * Ends the pass after a normal stop. The iterator is done and the guard closes its source.
     *
     * @throws RuntimeException if closing a source failed
     */
    @Override
    public final void close() {
        state = State.DONE;
        clearValue();
        guard.closeAtStop();
    }

    /**
     * Ends the pass of {@code maybeOurs} when it is a {@code PullIterator}; does nothing for any
     * other iterator.
     *
     * @param maybeOurs an iterator of unknown origin
     */
    static void closeOwnPass(Iterator<?> maybeOurs) {
        if (maybeOurs instanceof PullIterator<?> own) {
            own.close();
        }
    }

    /**
     * Ends the pass of {@code maybeOurs} after a failure when it is a {@code PullIterator}; does
     * nothing for any other iterator.
     *
     * @param maybeOurs an iterator of unknown origin
     * @param failure   the throwable that stopped the pass
     */
    static void abortOwnPass(Iterator<?> maybeOurs, Throwable failure) {
        if (maybeOurs instanceof PullIterator<?> own) {
            own.abort(failure);
        }
    }

    /**
     * Turns terminal mode on for the pass of {@code maybeOurs} when it is a
     * {@code PullIterator}; does nothing for any other iterator. In terminal mode a failing
     * close at the end of the pass does not throw from {@code hasNext()}; the failure waits for
     * {@link #finishOwnPass(Iterator)}.
     *
     * @param maybeOurs an iterator of unknown origin
     */
    static void enterTerminalMode(Iterator<?> maybeOurs) {
        if (maybeOurs instanceof PullIterator<?> own) {
            own.guard.enterTerminalMode();
        }
    }

    /**
     * Ends the pass of {@code maybeOurs} when it is a {@code PullIterator} and throws the close
     * failure that terminal mode kept: a {@code RuntimeException} or an {@code Error} unchanged,
     * a checked exception wrapped in a {@link DiwanCollectionsSourceCloseFailedException}. Does
     * nothing for any other iterator, and nothing more when no failure waits.
     *
     * @param maybeOurs an iterator of unknown origin
     * @throws RuntimeException if a kept close failure is unchecked or was wrapped
     * @throws Error            if a kept close failure is an error
     */
    static void finishOwnPass(Iterator<?> maybeOurs) {
        if (maybeOurs instanceof PullIterator<?> own) {
            own.close();
            Throwable pending = own.guard.takePending();
            if (pending != null) {
                PassGuard.throwCloseFailure(pending);
            }
        }
    }

    /**
     * Returns the guard of this pass.
     *
     * @return the guard given at construction
     */
    final PassGuard guard() {
        return guard;
    }

    private void clearValue() {
        value = null;
        hasValue = false;
    }
}
