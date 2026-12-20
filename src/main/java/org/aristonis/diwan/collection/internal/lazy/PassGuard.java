// --- about start ---
// desc: Holds the state of one pass and is the only code that closes a source.
// outline: PassGuard(closeableOrNull), markStarted, closeAtStop, closeAfterFailure,
//   adopt, release, adoptIfOwn, releaseIfOwn, childCount, splitOff, addSplit, splitCount,
//   enterTerminalMode, takePending, throwCloseFailure; children and splits end on every close
//   call, the source once; in terminal mode close failures go to one shared holder that keeps
//   the first, 16 suppressed and a count of the dropped rest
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

    private AutoCloseable closeableOrNull;
    private final List<PullIterator<?>> children = new ArrayList<>();
    private final List<PassGuard> splits = new ArrayList<>();
    private boolean closed;
    private boolean ownRetry;
    private boolean started;
    private PendingFailure pending;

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
     * Ends the pass after a normal stop: closes the child passes, then the split guards, then
     * the own source.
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
        Throwable primary = closeAll(null);
        if (primary == null) {
            return;
        }
        if (pending != null) {
            pending.store(primary);
            return;
        }
        throwCloseFailure(primary);
    }

    /**
     * Rethrows a close failure the way {@link #closeAtStop()} does: a {@code RuntimeException}
     * or an {@code Error} unchanged, a checked exception wrapped in a
     * {@link DiwanCollectionsSourceCloseFailedException}. Never returns normally.
     *
     * @param failure the close failure to throw
     * @throws RuntimeException if the failure is unchecked or was wrapped
     * @throws Error            if the failure is an error
     */
    static void throwCloseFailure(Throwable failure) {
        if (failure instanceof RuntimeException || failure instanceof Error) {
            throwUnchecked(failure);
        }
        throw new DiwanCollectionsSourceCloseFailedException((Exception) failure);
    }

    /**
     * Turns terminal mode on. The source still closes at once at every close point, but a close
     * failure is stored in one shared holder instead of thrown. The same holder goes to every
     * child and split guard already open, and to every one added later. Calling it again keeps
     * the holder of the first call.
     */
    void enterTerminalMode() {
        shareHolder(pending == null ? new PendingFailure() : pending);
    }

    /**
     * Reads and clears the stored close failure.
     *
     * @return the stored failure with later ones suppressed on it, or {@code null} when none is
     *         stored or terminal mode is off
     */
    Throwable takePending() {
        return pending == null ? null : pending.take();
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
        suppress(primary, closeAll(primary));
        suppress(primary, takePending());
    }

    /**
     * Registers a child pass that this pass must end before it closes its own source.
     *
     * @param child the child pass iterator
     */
    void adopt(PullIterator<?> child) {
        children.add(child);
        if (pending != null) {
            child.guard().shareHolder(pending);
        }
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
     * Moves the source of this guard, for this pass, into a new guard and registers that guard
     * as a split of this one. This guard owns no source afterwards; a {@code null} source moves
     * as {@code null}, so a pass that keeps its source open stays open.
     *
     * @return the new split guard, which owns the moved source
     */
    PassGuard splitOff() {
        PassGuard split = new PassGuard(closeableOrNull);
        closeableOrNull = null;
        addSplit(split);
        return split;
    }

    /**
     * Registers a guard that this pass must end after its children and before its own source.
     * The split ends its own children, splits and source the same way.
     *
     * @param split the guard to end with this one
     */
    void addSplit(PassGuard split) {
        splits.add(split);
        if (pending != null) {
            split.shareHolder(pending);
        }
    }

    /**
     * Counts the split guards this guard holds.
     *
     * @return the number of registered splits
     */
    int splitCount() {
        return splits.size();
    }

    /**
     * Ends this guard: children, then splits, then the own source, each step in its own try.
     * The closed flag is set before any {@code close()} runs.
     *
     * @param skip a Throwable that must not be added as suppressed to itself, or {@code null}
     * @return the first failure with later ones suppressed on it, or {@code null}
     */
    private Throwable closeAll(Throwable skip) {
        boolean first = !closed || ownRetry;
        closed = true;
        Throwable primary = closeChildren(skip);
        for (PassGuard split : new ArrayList<>(splits)) {
            primary = merge(primary, split.closeAll(skip), skip);
        }
        return first ? merge(primary, closeOwn(), skip) : primary;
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

    /**
     * Sets the shared holder here and on every open child and split, recursively. A failure
     * already stored in another holder moves into the new one.
     *
     * @param holder the holder every guard of the pass tree shares
     */
    private void shareHolder(PendingFailure holder) {
        if (pending == holder) {
            return;
        }
        if (pending != null) {
            holder.store(pending.take());
        }
        pending = holder;
        for (PullIterator<?> child : new ArrayList<>(children)) {
            child.guard().shareHolder(holder);
        }
        for (PassGuard split : new ArrayList<>(splits)) {
            split.shareHolder(holder);
        }
    }

    /**
     * One slot for the close failure of a pass tree in terminal mode. The first stored failure is
     * primary; at most {@code MAX_SUPPRESSED_CLOSE_FAILURES} later ones are suppressed on it, and
     * the rest are only counted. {@link #take()} adds one last suppressed note with that count.
     */
    private static final class PendingFailure {

        private static final int MAX_SUPPRESSED_CLOSE_FAILURES = 16;

        private Throwable failure;
        private int suppressedCount;
        private int droppedCount;

        /** Stores a failure; the first one is primary, later ones are suppressed or counted. */
        void store(Throwable next) {
            if (next == null || next == failure) {
                return;
            }
            if (failure == null) {
                failure = next;
            } else if (suppressedCount < MAX_SUPPRESSED_CLOSE_FAILURES) {
                suppressedCount++;
                failure.addSuppressed(next);
            } else {
                droppedCount++;
            }
        }

        /** Reads and clears the slot. */
        Throwable take() {
            Throwable taken = failure;
            if (taken != null && droppedCount > 0) {
                taken.addSuppressed(new RuntimeException(
                        droppedCount + " more close failures were dropped"));
            }
            failure = null;
            suppressedCount = 0;
            droppedCount = 0;
            return taken;
        }
    }

    private static Throwable merge(Throwable primary, Throwable failure, Throwable skip) {
        if (primary == null) {
            return failure;
        }
        if (failure != skip) {
            suppress(primary, failure);
        }
        return primary;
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
