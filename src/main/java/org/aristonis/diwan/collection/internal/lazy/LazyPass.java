// --- about start ---
// desc: The one pass handle of a terminal: opens the pass when the body asks for it, ends it
//   after the body, and puts a close failure in the right place.
// outline: LazyPass, run, iterator, abort, finish
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyEnumerable;

/**
 * The handle a terminal reads its pass through. A terminal gives its body to
 * {@link #run(LazyEnumerable, boolean, Function)}; the body reads the handle in a for-each loop
 * and the handle ends the pass.
 *
 * <p>The pass opens on the first {@link #iterator()} call, so a body that fails before it
 * reads opens nothing and closes nothing. The handle gives out one iterator only. The class is
 * not thread-safe; a pass belongs to one thread.
 *
 * <p>When the body ends normally, the pass is finished: a close failure that terminal mode
 * kept is thrown, a checked one wrapped. When the body throws, the pass is aborted, the close
 * failure is added to that throwable as suppressed, and the same throwable is rethrown. The
 * source closes once either way.
 *
 * @param <T> the element type
 */
final class LazyPass<T> implements Iterable<T> {

    private final LazyEnumerable<T> view;
    private final boolean terminalMode;
    private Iterator<T> opened;

    private LazyPass(LazyEnumerable<T> view, boolean terminalMode) {
        this.view = view;
        this.terminalMode = terminalMode;
    }

    /**
     * Runs {@code body} on one pass of {@code view} and ends the pass.
     *
     * @param view         the view to read
     * @param terminalMode {@code true} to keep a close failure of the source for the end of the
     *                     body instead of throwing it from the last {@code hasNext()}
     * @param body         the terminal; it reads the handle it gets and returns the result
     * @param <T>          the element type
     * @param <R>          the result type
     * @return the result of {@code body}
     * @throws RuntimeException if the body or the close of the source throws one
     * @throws Error            if the body or the close of the source throws one
     */
    static <T, R> R run(LazyEnumerable<T> view, boolean terminalMode,
            Function<? super Iterable<T>, ? extends R> body) {
        LazyPass<T> handle = new LazyPass<>(view, terminalMode);
        R result;
        try {
            result = body.apply(handle);
        } catch (Throwable failure) {
            handle.abort(failure);
            throw failure;
        }
        handle.finish();
        return result;
    }

    /**
     * Opens the pass.
     *
     * @return the iterator of the pass
     * @throws IllegalStateException if the pass was opened before
     */
    @Override
    public Iterator<T> iterator() {
        if (opened != null) {
            throw new IllegalStateException("A terminal pass gives out one iterator only.");
        }
        Iterator<T> it = view.iterator();
        if (terminalMode) {
            PullIterator.enterTerminalMode(it);
        }
        opened = it;
        return it;
    }

    private void abort(Throwable failure) {
        if (opened != null) {
            PullIterator.abortOwnPass(opened, failure);
        }
    }

    private void finish() {
        if (opened != null) {
            PullIterator.finishOwnPass(opened);
        }
    }
}
