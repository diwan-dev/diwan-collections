// --- about start ---
// desc: The lazy zip step: pairs a chain with another iterable by position, the longer side
//   decides, the finished side gives null.
// outline: zip, ZipPipe
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.Iterator;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Builds the lazy zip step. The step reads its parent and another iterable side by side, one
 * element of each per round, and joins the two with a combiner. The longer side decides the
 * length; a side that is used up gives {@code null} for the rest of the pass.
 *
 * <p>The iterator of the other side is requested in the first pull of a pass, never when the
 * pass opens. Each side is asked {@code hasNext()} at most once per round and never again after
 * it answered {@code false}.
 *
 * <p>The parent chain gets its own guard, split off from the guard of the pass, so the chain
 * source closes as soon as the parent is used up while a longer other side keeps reading. An
 * other side that is a pass of a Diwan lazy view is adopted into the guard of the pass and
 * released when it is used up; a raw {@code AutoCloseable} other side is never closed.
 */
final class LazyZip {

    private LazyZip() {
    }

    /**
     * Pairs the elements of the parent with the elements of the other iterable by position.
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
    static <T, U, R> Pipe<R> zip(Pipe<T> parent, Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return new ZipPipe<>(parent, other, combiner);
    }

    /** The zip step: a parent step, the other iterable and the combiner. */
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
