// --- about start ---
// desc: Predicate slicing pipes of a lazy chain: takeWhile, takeUntil, skipWhile, skipUntil.
// outline: takeWhile, takeUntil, skipWhile, skipUntil
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Pipes that cut a lazy chain by a predicate. Each pipe pulls the upstream only when its own
 * iterator is pulled, so the skip work of {@code skipWhile} and {@code skipUntil} runs on the
 * first pull and not when the chain is built. A {@code null} element is passed to the predicate
 * like any other element.
 *
 * <p>{@code takeWhile} and {@code takeUntil} pull the stopping element once, do not yield it and
 * pull nothing after it. The stop ends the pass through the pull iterator, which closes an opened
 * source once.
 */
final class LazySlicingWhile {

    private LazySlicingWhile() {
    }

    /**
     * Yields elements until the test first refuses one.
     *
     * @param upstream the step to read from
     * @param test     the test that every yielded element passes
     * @param <T>      the element type
     * @return a pipe that stops at the first refused element, which is not yielded
     * @throws NullPointerException if {@code upstream} or {@code test} is {@code null}
     */
    static <T> Pipe<T> takeWhile(Pipe<T> upstream, Predicate<? super T> test) {
        Objects.requireNonNull(upstream, "upstream");
        Objects.requireNonNull(test, "test");
        return guard -> new TakeIterator<>(guard, upstream.open(guard), test, true);
    }

    /**
     * Yields elements until the test first accepts one.
     *
     * @param upstream the step to read from
     * @param test     the test that ends the pass when an element passes it
     * @param <T>      the element type
     * @return a pipe that stops at the first accepted element, which is not yielded
     * @throws NullPointerException if {@code upstream} or {@code test} is {@code null}
     */
    static <T> Pipe<T> takeUntil(Pipe<T> upstream, Predicate<? super T> test) {
        Objects.requireNonNull(upstream, "upstream");
        Objects.requireNonNull(test, "test");
        return guard -> new TakeIterator<>(guard, upstream.open(guard), test, false);
    }

    /**
     * Drops elements while the test accepts them.
     *
     * @param upstream the step to read from
     * @param test     the test that a dropped element passes
     * @param <T>      the element type
     * @return a pipe that yields the first refused element and all after it
     * @throws NullPointerException if {@code upstream} or {@code test} is {@code null}
     */
    static <T> Pipe<T> skipWhile(Pipe<T> upstream, Predicate<? super T> test) {
        Objects.requireNonNull(upstream, "upstream");
        Objects.requireNonNull(test, "test");
        return guard -> new SkipIterator<>(guard, upstream.open(guard), test, true);
    }

    /**
     * Drops elements until the test accepts one.
     *
     * @param upstream the step to read from
     * @param test     the test that ends the dropping when an element passes it
     * @param <T>      the element type
     * @return a pipe that yields the first accepted element and all after it
     * @throws NullPointerException if {@code upstream} or {@code test} is {@code null}
     */
    static <T> Pipe<T> skipUntil(Pipe<T> upstream, Predicate<? super T> test) {
        Objects.requireNonNull(upstream, "upstream");
        Objects.requireNonNull(test, "test");
        return guard -> new SkipIterator<>(guard, upstream.open(guard), test, false);
    }

    private static final class TakeIterator<T> extends PullIterator<T> {

        private final PullIterator<T> source;
        private final Predicate<? super T> test;
        private final boolean continueWhenAccepted;

        TakeIterator(PassGuard guard, PullIterator<T> source, Predicate<? super T> test,
                boolean continueWhenAccepted) {
            super(guard);
            this.source = source;
            this.test = test;
            this.continueWhenAccepted = continueWhenAccepted;
        }

        @Override
        boolean advance() {
            if (!source.hasNext()) {
                return false;
            }
            T element = source.next();
            if (test.test(element) != continueWhenAccepted) {
                return false;
            }
            setNext(element);
            return true;
        }
    }

    private static final class SkipIterator<T> extends PullIterator<T> {

        private final PullIterator<T> source;
        private final Predicate<? super T> test;
        private final boolean dropWhenAccepted;
        private boolean dropping = true;

        SkipIterator(PassGuard guard, PullIterator<T> source, Predicate<? super T> test,
                boolean dropWhenAccepted) {
            super(guard);
            this.source = source;
            this.test = test;
            this.dropWhenAccepted = dropWhenAccepted;
        }

        @Override
        boolean advance() {
            while (source.hasNext()) {
                T element = source.next();
                if (dropping && test.test(element) == dropWhenAccepted) {
                    continue;
                }
                dropping = false;
                setNext(element);
                return true;
            }
            return false;
        }
    }
}
