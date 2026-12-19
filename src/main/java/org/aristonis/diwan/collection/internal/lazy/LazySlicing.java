// --- about start ---
// desc: Count slicing pipes of a lazy chain: take and skip, with negative counts reading the
//   last n elements.
// outline: take, skip, TakeIterator, SkipIterator
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Objects;

/**
 * Pipes that cut a lazy chain by a count. Each pipe pulls the upstream only when its own
 * iterator is pulled, so the drop work of {@code skip} runs on the first pull and not when the
 * chain is built.
 *
 * <p>A negative count gives the last {@code n} elements for both {@code take} and {@code skip}.
 * The pipe reads the whole upstream before the first element is yielded and keeps at most
 * {@code n} elements. The count is widened to {@code long} before the sign flip, so
 * {@code Integer.MIN_VALUE} does not overflow.
 */
final class LazySlicing {

    private LazySlicing() {
    }

    /**
     * Yields the first {@code count} elements, or the last {@code -count} for a negative count.
     *
     * <p>With a positive count the pipe answers "no more" after the last wanted element without
     * asking the upstream again, and ends the pass at that element. With a count of zero the
     * pipe never opens the upstream, so a source that was not started is not closed.
     *
     * @param upstream the step to read from
     * @param count    the number of elements to take; negative counts the last elements
     * @param <T>      the element type
     * @return a pipe that yields the selected elements in order
     * @throws NullPointerException if {@code upstream} is {@code null}
     */
    static <T> Pipe<T> take(Pipe<T> upstream, int count) {
        Objects.requireNonNull(upstream, "upstream");
        if (count == 0) {
            return LazySources.none();
        }
        if (count < 0) {
            return guard -> LazyLastN.lastOf(upstream.open(guard), guard, -(long) count);
        }
        return guard -> new TakeIterator<>(guard, upstream.open(guard), count);
    }

    /**
     * Drops the first {@code count} elements, or keeps the last {@code -count} for a negative
     * count.
     *
     * @param upstream the step to read from
     * @param count    the number of elements to drop; negative keeps the last elements
     * @param <T>      the element type
     * @return a pipe that yields the remaining elements in order
     * @throws NullPointerException if {@code upstream} is {@code null}
     */
    static <T> Pipe<T> skip(Pipe<T> upstream, int count) {
        Objects.requireNonNull(upstream, "upstream");
        if (count == 0) {
            return upstream;
        }
        if (count < 0) {
            return guard -> LazyLastN.lastOf(upstream.open(guard), guard, -(long) count);
        }
        return guard -> new SkipIterator<>(guard, upstream.open(guard), count);
    }

    private static final class TakeIterator<T> extends PullIterator<T> {

        private final PassGuard guard;
        private final PullIterator<T> source;
        private final int limit;
        private int taken;

        TakeIterator(PassGuard guard, PullIterator<T> source, int limit) {
            super(guard);
            this.guard = guard;
            this.source = source;
            this.limit = limit;
        }

        @Override
        boolean advance() {
            if (taken >= limit || !source.hasNext()) {
                return false;
            }
            T element = source.next();
            taken++;
            if (taken == limit) {
                guard.closeAtStop();
            }
            setNext(element);
            return true;
        }
    }

    private static final class SkipIterator<T> extends PullIterator<T> {

        private final PullIterator<T> source;
        private final int toDrop;
        private boolean isDropped;

        SkipIterator(PassGuard guard, PullIterator<T> source, int toDrop) {
            super(guard);
            this.source = source;
            this.toDrop = toDrop;
        }

        @Override
        boolean advance() {
            if (!isDropped) {
                isDropped = true;
                for (int i = 0; i < toDrop; i++) {
                    if (!source.hasNext()) {
                        return false;
                    }
                    source.next();
                }
            }
            if (!source.hasNext()) {
                return false;
            }
            setNext(source.next());
            return true;
        }
    }
}
