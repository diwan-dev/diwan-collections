// --- about start ---
// desc: One step of a lazy chain: opens the pull iterator of one pass.
// outline: Pipe.open
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

/**
 * One step of a lazy chain. A step holds no pass state; each {@link #open} call starts a new
 * pass whose state lives in the returned iterator and in its guard.
 *
 * @param <T> the element type the step produces
 */
interface Pipe<T> {

    /**
     * Opens a new pass of this step.
     *
     * @param guard the guard of the pass that this iterator belongs to
     * @return a fresh pull iterator for the pass
     */
    PullIterator<T> open(PassGuard guard);
}
