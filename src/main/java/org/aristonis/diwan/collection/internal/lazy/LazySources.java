// --- about start ---
// desc: The pipes where a lazy chain gets its items: an Iterable, an integer range, a counted
//   factory and the empty source.
// outline: fromIterable, range, times, none
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Source pipes of a lazy chain. Each pipe opens its source when a pass starts, never when the
 * chain is built.
 *
 * <p>{@code range} and {@code times} count in a {@code long}, so a bound at
 * {@link Integer#MAX_VALUE} or {@link Integer#MIN_VALUE} ends and never wraps around. Only
 * {@code fromIterable} reads a source that can be closed; the others own nothing to close.
 */
final class LazySources {

    private LazySources() {
    }

    /**
     * Returns a pipe over an {@code Iterable}. The pass calls {@code source.iterator()} when it
     * starts and marks the guard as started right after, so a failing {@code iterator()} closes
     * nothing. When the source runs out, the pass closes through its guard. A failure of the
     * source passes through unwrapped. When {@code iterator()} returns a pass of another lazy
     * view, the guard adopts it, so an early stop ends that inner pass too.
     *
     * @param source the source to read
     * @param <T>    the element type
     * @return a pipe that reads {@code source} once per pass
     * @throws NullPointerException if {@code source} is {@code null}
     */
    static <T> Pipe<T> fromIterable(Iterable<? extends T> source) {
        Objects.requireNonNull(source, "source");
        return guard -> {
            Iterator<? extends T> iterator = source.iterator();
            guard.adoptIfOwn(iterator);
            guard.markStarted();
            return new PullIterator<T>(guard) {
                @Override
                boolean advance() {
                    if (!iterator.hasNext()) {
                        guard.releaseIfOwn(iterator);
                        return false;
                    }
                    setNext(iterator.next());
                    return true;
                }
            };
        };
    }

    /**
     * Returns a pipe over the integers from {@code from} to {@code to}, both included, counting
     * up or down. Equal bounds give one value. There is no size limit.
     *
     * @param from the first value
     * @param to   the last value
     * @return a pipe that counts from {@code from} to {@code to}
     */
    static Pipe<Integer> range(int from, int to) {
        long step = from <= to ? 1L : -1L;
        return guard -> new PullIterator<Integer>(guard) {
            private long cursor = from;
            private boolean finished;

            @Override
            boolean advance() {
                if (finished) {
                    return false;
                }
                setNext((int) cursor);
                if (cursor == to) {
                    finished = true;
                } else {
                    cursor += step;
                }
                return true;
            }
        };
    }

    /**
     * Returns a pipe of {@code factory(1)} up to {@code factory(count)}. The factory runs once
     * per pulled item. A {@code count} below one gives no item.
     *
     * @param count   the number of items
     * @param factory the function that builds an item from its one-based position
     * @param <T>     the element type
     * @return a pipe that calls {@code factory} only when an item is pulled
     * @throws NullPointerException if {@code factory} is {@code null}
     */
    static <T> Pipe<T> times(int count, IntFunction<? extends T> factory) {
        Objects.requireNonNull(factory, "factory");
        return guard -> new PullIterator<T>(guard) {
            private long counter;

            @Override
            boolean advance() {
                if (counter >= count) {
                    return false;
                }
                counter++;
                setNext(factory.apply((int) counter));
                return true;
            }
        };
    }

    /**
     * Returns a pipe with no item.
     *
     * @param <T> the element type
     * @return an empty pipe
     */
    static <T> Pipe<T> none() {
        return guard -> new PullIterator<T>(guard) {
            @Override
            boolean advance() {
                return false;
            }
        };
    }
}
