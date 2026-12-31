// --- about start ---
// desc: Count slicing pipes of a lazy chain: take, takeLast and skip.
// outline: take, takeLast, skip, TakeIterator, SkipIterator
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Objects;
import org.aristonis.diwan.collection.exception.DiwanCollectionsCountTooSmallException;

/**
 * Pipes that cut a lazy chain by a count. Each pipe pulls the upstream only when its own
 * iterator is pulled, so the drop work of {@code skip} runs on the first pull and not when the
 * chain is built.
 *
 * <p>A count below zero is refused when the pipe is built. {@code takeLast} reads the whole
 * upstream before the first element is yielded and keeps at most {@code count} elements.
 */
final class LazySlicing {

    private LazySlicing() {
    }

    /**
     * Yields the first {@code count} elements.
     *
     * <p>The pipe answers "no more" after the last wanted element without asking the upstream
     * again, and ends the pass at that element. With a count of zero the pipe never opens the
     * upstream, so a source that was not started is not closed.
     *
     * @param upstream the step to read from
     * @param count    the most elements to take, at least zero
     * @param <T>      the element type
     * @return a pipe that yields the first elements in order
     * @throws NullPointerException if {@code upstream} is {@code null}
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     */
    static <T> Pipe<T> take(Pipe<T> upstream, int count) {
        Objects.requireNonNull(upstream, "upstream");
        requireCount("take", count);
        if (count == 0) {
            return LazySources.none();
        }
        return guard -> new TakeIterator<>(guard, upstream.open(guard), count);
    }

    /**
     * Yields the last {@code count} elements. With a count of zero the pipe never opens the
     * upstream.
     *
     * @param upstream the step to read from
     * @param count    the most elements to take, at least zero
     * @param <T>      the element type
     * @return a pipe that yields the last elements in order
     * @throws NullPointerException if {@code upstream} is {@code null}
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     */
    static <T> Pipe<T> takeLast(Pipe<T> upstream, int count) {
        Objects.requireNonNull(upstream, "upstream");
        requireCount("takeLast", count);
        if (count == 0) {
            return LazySources.none();
        }
        return guard -> LazyLastN.lastOf(upstream.open(guard), guard, count);
    }

    /**
     * Drops the first {@code count} elements.
     *
     * @param upstream the step to read from
     * @param count    the number of elements to drop, at least zero
     * @param <T>      the element type
     * @return a pipe that yields the remaining elements in order
     * @throws NullPointerException if {@code upstream} is {@code null}
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     */
    static <T> Pipe<T> skip(Pipe<T> upstream, int count) {
        Objects.requireNonNull(upstream, "upstream");
        requireCount("skip", count);
        if (count == 0) {
            return upstream;
        }
        return guard -> new SkipIterator<>(guard, upstream.open(guard), count);
    }

    private static void requireCount(String member, int count) {
        if (count < 0) {
            throw new DiwanCollectionsCountTooSmallException(member, count);
        }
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
