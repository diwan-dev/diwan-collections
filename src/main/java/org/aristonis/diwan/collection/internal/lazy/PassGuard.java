// --- about start ---
// desc: Holds the state of one pass and is the only code that closes a source.
// outline: PassGuard(closeableOrNull), markStarted, closeAtStop, closeAfterFailure,
//   adopt, release, adoptIfOwn, releaseIfOwn, childCount; children end on every close
//   call, the source once
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;

/**
 * Holds the state of one pass over a lazy chain: whether the pass has ended and the source to
 * close. The pass state lives in this object, one per {@code iterator()} call, and never in the
 * view.
 *
 * <p>This class is the only place that calls {@code close()}. A pass closes at most once: the
 * closed flag is set before {@code close()} runs, so a later call does nothing, even when the
 * close itself failed. The one exception is a {@code StackOverflowError} thrown by the close:
 * the pass was then too deep to finish it, so the next call, made from a shallower frame, tries
 * again. The guard also keeps the child passes that a chain opens (the inner
 * passes of concat and flatMap) and ends them before it closes its own source.
 *
 * <p>The class is not thread-safe; a pass belongs to one thread.
 */
final class PassGuard {

    private final AutoCloseable closeableOrNull;
    private final List<PullIterator<?>> children = new ArrayList<>();
    private boolean closed;
    private boolean ownRetry;
    private boolean started;

    /**
     * Creates the guard of one pass.
     *
     * @param closeableOrNull the source to close when the pass ends, or {@code null} when the
     *                        source is not closed by this pass
     */
    PassGuard(AutoCloseable closeableOrNull) {
        this.closeableOrNull = closeableOrNull;
    }

    /**
     * Records that the source was opened. The source pipe calls this right after the source's
     * iterator was obtained; a pass that never started closes no source.
     */
    void markStarted() {
        started = true;
    }

    /**
     * Ends the pass after a normal stop: closes the child passes, then the own source.
     *
     * <p>A {@code RuntimeException} or an {@code Error} from a close passes through unchanged. A
     * checked exception from the source's close becomes a
     * {@link DiwanCollectionsSourceCloseFailedException} with that exception as its cause. When a
     * child fails first, that failure is thrown and the source close failure is added to it as
     * suppressed. The source is closed once even when a child fails, and only when the pass
     * started; a close that failed with a {@code StackOverflowError} is tried again by the next
     * call. A later call ends only the children adopted since, and does not close the source
     * again.
     *
     * @throws RuntimeException if a close failed with an unchecked exception or a checked one
     *                          that was wrapped
     * @throws Error            if a close failed with an error
     */
    void closeAtStop() {
        boolean first = !closed || ownRetry;
        closed = true;
        Throwable primary = closeChildren(null);
        Throwable own = first ? closeOwn() : null;
        if (primary == null && own == null) {
            return;
        }
        if (primary != null) {
            suppress(primary, own);
            throwUnchecked(primary);
        }
        throwUnchecked(own instanceof RuntimeException || own instanceof Error
                ? own
                : new DiwanCollectionsSourceCloseFailedException((Exception) own));
    }

    /**
     * Ends the pass after a {@code Throwable} stopped it: closes the child passes, then the own
     * source (only when the pass started), and adds every close failure to {@code primary} as
     * suppressed. Never throws. A failure that is the same instance as {@code primary} is not
     * added. A later call ends only the children adopted since, and does not close the source
     * again.
     *
     * @param primary the {@code Throwable} that stopped the pass
     */
    void closeAfterFailure(Throwable primary) {
        boolean first = !closed || ownRetry;
        closed = true;
        suppress(primary, closeChildren(primary));
        if (first) {
            suppress(primary, closeOwn());
        }
    }

    /**
     * Registers a child pass that this pass must end before it closes its own source.
     *
     * @param child the child pass iterator
     */
    void adopt(PullIterator<?> child) {
        children.add(child);
    }

    /**
     * Forgets a child pass that has ended. The guard holds no reference to it afterwards.
     *
     * @param child the child pass iterator given to {@link #adopt}
     */
    void release(PullIterator<?> child) {
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i) == child) {
                children.remove(i);
                return;
            }
        }
    }

    /**
     * Adopts an inner iterator when it is a pass of a lazy view of this library.
     *
     * <p>An iterator of any other kind is left alone: the chain never closes it.
     *
     * @param inner the iterator an inner source returned
     */
    void adoptIfOwn(Iterator<?> inner) {
        if (inner instanceof PullIterator<?> own) {
            adopt(own);
        }
    }

    /**
     * Releases an inner iterator that is used up when it is a pass of a lazy view of this library.
     *
     * @param used the inner iterator that has no more items
     */
    void releaseIfOwn(Iterator<?> used) {
        if (used instanceof PullIterator<?> own) {
            release(own);
        }
    }

    /**
     * Counts the child passes the guard holds.
     *
     * @return the number of adopted children that were not released
     */
    int childCount() {
        return children.size();
    }

    /**
     * Ends every child pass, each one under its own close policy.
     *
     * @param skip a Throwable that must not be added as suppressed to itself, or {@code null}
     * @return the first child failure with later ones suppressed on it, or {@code null}
     */
    private Throwable closeChildren(Throwable skip) {
        List<PullIterator<?>> open = new ArrayList<>(children);
        children.clear();
        Throwable first = null;
        for (PullIterator<?> child : open) {
            try {
                child.close();
            } catch (RuntimeException | Error failure) {
                if (first == null) {
                    first = failure;
                } else if (failure != skip) {
                    suppress(first, failure);
                }
            }
        }
        return first;
    }

    /**
     * Closes the own source once. A {@code StackOverflowError} from the close leaves the source
     * open for a retry by the next call.
     *
     * @return the failure of the close, or {@code null}
     */
    private Throwable closeOwn() {
        if (closeableOrNull == null || !started) {
            return null;
        }
        ownRetry = false;
        try {
            closeableOrNull.close();
            return null;
        } catch (Exception | Error failure) {
            ownRetry = failure instanceof StackOverflowError;
            if (failure instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return failure;
        }
    }

    private static void suppress(Throwable primary, Throwable failure) {
        if (failure != null && failure != primary) {
            primary.addSuppressed(failure);
        }
    }

    private static void throwUnchecked(Throwable failure) {
        if (failure instanceof Error error) {
            throw error;
        }
        throw (RuntimeException) failure;
    }
}
