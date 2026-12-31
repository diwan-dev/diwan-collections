// --- about start ---
// desc: The lazy zip steps: pair a chain with another iterable by position. zip ends with the
//   shorter side; zipAll runs to the longer side and gives null for the finished one.
// outline: zip, zipAll, ZipPipe, ZipAllPipe
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Builds the lazy zip steps. A step reads its parent and another iterable side by side, one
 * element of each per round, and joins the two with a combiner. With {@code zip} the shorter
 * side decides the length. With {@code zipAll} the longer side does, and a side that is used up
 * gives {@code null} for the rest of the pass.
 *
 * <p>The iterator of the other side is requested in the first pull of a pass, never when the
 * pass opens. Each side is asked {@code hasNext()} at most once per round and never again after
 * it answered {@code false}.
 *
 * <p>The parent chain gets its own guard, split off from the guard of the pass, so the chain
 * source closes as soon as the parent is used up while a longer other side of {@code zipAll}
 * keeps reading. An other side that is a pass of a Diwan lazy view is adopted into the guard of
 * the pass; {@code zipAll} releases it when it is used up. A raw {@code AutoCloseable} other
 * side is never closed.
 */
final class LazyZip {

    private LazyZip() {
    }

    /**
     * Pairs the elements of the parent with the elements of the other iterable by position, up to
     * the end of the shorter side.
     *
     * @param parent the step to read
     * @param other the iterable to pair with; its iterator is requested in the first pull
     * @param combiner joins one element of each side
     * @param <T> the element type of the parent
     * @param <U> the element type of the other iterable
     * @param <R> the element type of the result
     * @return the zipping step
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    static <T, U, R> Pipe<R> zip(Pipe<T> parent, Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return new ZipPipe<>(parent, other, combiner);
    }

    /**
     * Pairs the elements of the parent with the elements of the other iterable by position, up to
     * the end of the longer side.
     *
     * @param parent the step to read
     * @param other the iterable to pair with; its iterator is requested in the first pull
     * @param combiner joins one element of each side; a finished side passes {@code null}
     * @param <T> the element type of the parent
     * @param <U> the element type of the other iterable
     * @param <R> the element type of the result
     * @return the zipping step
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    static <T, U, R> Pipe<R> zipAll(Pipe<T> parent, Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return new ZipAllPipe<>(parent, other, combiner);
    }

    /** The zip step that ends with the shorter side. */
    private static final class ZipPipe<T, U, R> implements Pipe<R> {

        private final Pipe<T> parent;
        private final Iterable<? extends U> other;
        private final BiFunction<? super T, ? super U, ? extends R> combiner;

        ZipPipe(Pipe<T> parent, Iterable<? extends U> other,
                BiFunction<? super T, ? super U, ? extends R> combiner) {
            this.parent = parent;
            this.other = other;
            this.combiner = combiner;
        }

        @Override
        public PullIterator<R> open(PassGuard guard) {
            PullIterator<T> left = parent.open(guard.splitOff());
            return new PullIterator<R>(guard) {
                private Iterator<? extends U> right;

                // Returning false ends the pass, and its guard closes the side that has items left.
                @Override
                boolean advance() {
                    if (right == null) {
                        right = Objects.requireNonNull(other.iterator(), "other iterator");
                        guard.adoptIfOwn(right);
                    }
                    if (!left.hasNext() || !right.hasNext()) {
                        return false;
                    }
                    setNext(combiner.apply(left.next(), right.next()));
                    return true;
                }
            };
        }
    }

    /** The zip step that runs to the end of the longer side. */
    private static final class ZipAllPipe<T, U, R> implements Pipe<R> {

        private final Pipe<T> parent;
        private final Iterable<? extends U> other;
        private final BiFunction<? super T, ? super U, ? extends R> combiner;

        ZipAllPipe(Pipe<T> parent, Iterable<? extends U> other,
                BiFunction<? super T, ? super U, ? extends R> combiner) {
            this.parent = parent;
            this.other = other;
            this.combiner = combiner;
        }

        @Override
        public PullIterator<R> open(PassGuard guard) {
            PassGuard leftGuard = guard.splitOff();
            PullIterator<T> left = parent.open(leftGuard);
            return new PullIterator<R>(guard) {
                private Iterator<? extends U> right;
                private boolean leftDone;
                private boolean rightDone;

                @Override
                boolean advance() {
                    if (right == null) {
                        right = Objects.requireNonNull(other.iterator(), "other iterator");
                        guard.adoptIfOwn(right);
                    }
                    T leftItem = null;
                    U rightItem = null;
                    boolean found = false;
                    if (!leftDone) {
                        if (left.hasNext()) {
                            leftItem = left.next();
                            found = true;
                        } else {
                            leftDone = true;
                        }
                    }
                    if (!rightDone) {
                        if (right.hasNext()) {
                            rightItem = right.next();
                            found = true;
                        } else {
                            rightDone = true;
                            guard.releaseIfOwn(right);
                        }
                    }
                    if (!found) {
                        return false;
                    }
                    setNext(combiner.apply(leftItem, rightItem));
                    return true;
                }
            };
        }
    }
}
