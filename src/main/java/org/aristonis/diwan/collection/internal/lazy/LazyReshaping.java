// --- about start ---
// desc: Lazy steps that reshape the elements of a pass: filter, reject, map, flatMap, tapEach
//   and concat.
// outline: filter, map, flatMap, tapEach, concat, ConcatPipe
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullFlatMapResultException;

/**
 * Builds the lazy steps that reshape the elements of a pass. Each step reads its parent one
 * element at a time and holds no pass state; the state lives in the iterator of each pass.
 *
 * <p>Every step adds one call level per pulled element, except {@code concat}: a concat on a
 * concat step appends a part to it at the same level, so a long chain of concat calls reads
 * without deep recursion.
 *
 * <p>The chain never closes a raw {@code AutoCloseable} that a {@code concat} argument or a
 * {@code flatMap} result is. An inner iterator that is a pass of a Diwan lazy view is adopted
 * into the guard of the outer pass while it is open, so an early stop or a failure of the outer
 * pass ends it, and it is released when it is used up.
 */
final class LazyReshaping {

    private LazyReshaping() {
    }

    /**
     * Keeps the elements the test accepts, or refuses.
     *
     * @param parent the step to read
     * @param test the condition, called once per element; a {@code null} element is passed to it
     * @param keepAccepted {@code true} to keep the accepted elements, {@code false} to keep the
     *                     refused ones
     * @param <T> the element type
     * @return the filtering step
     */
    static <T> Pipe<T> filter(Pipe<T> parent, Predicate<? super T> test, boolean keepAccepted) {
        return guard -> {
            PullIterator<T> up = parent.open(guard);
            return new PullIterator<T>(guard) {
                @Override
                boolean advance() {
                    while (up.hasNext()) {
                        T element = up.next();
                        if (test.test(element) == keepAccepted) {
                            setNext(element);
                            return true;
                        }
                    }
                    return false;
                }
            };
        };
    }

    /**
     * Replaces each element with the result of the mapper.
     *
     * @param parent the step to read
     * @param mapper the function applied once per element; its result may be {@code null}
     * @param <T> the source element type
     * @param <R> the result element type
     * @return the mapping step
     */
    static <T, R> Pipe<R> map(Pipe<T> parent, Function<? super T, ? extends R> mapper) {
        return guard -> {
            PullIterator<T> up = parent.open(guard);
            return new PullIterator<R>(guard) {
                @Override
                boolean advance() {
                    if (!up.hasNext()) {
                        return false;
                    }
                    setNext(mapper.apply(up.next()));
                    return true;
                }
            };
        };
    }

    /**
     * Replaces each element with the elements of the iterable the mapper returns. The next
     * source element is read only when the previous result is used up, and each result is read
     * once. An empty result yields nothing.
     *
     * @param parent the step to read
     * @param mapper the function applied once per element; a {@code null} source element is
     *               passed to it
     * @param <T> the source element type
     * @param <R> the result element type
     * @return the flattening step
     * @throws DiwanCollectionsNullFlatMapResultException when a pass reads a source element
     *         whose mapper result is {@code null}
     */
    static <T, R> Pipe<R> flatMap(
            Pipe<T> parent, Function<? super T, ? extends Iterable<? extends R>> mapper) {
        return guard -> {
            PullIterator<T> up = parent.open(guard);
            return new PullIterator<R>(guard) {
                private Iterator<? extends R> inner;
                private long index;

                @Override
                boolean advance() {
                    while (true) {
                        if (inner != null) {
                            if (inner.hasNext()) {
                                setNext(inner.next());
                                return true;
                            }
                            guard.releaseIfOwn(inner);
                            inner = null;
                        }
                        if (!up.hasNext()) {
                            return false;
                        }
                        inner = openInner(guard, apply(up.next()));
                    }
                }

                private Iterable<? extends R> apply(T element) {
                    long at = index++;
                    Iterable<? extends R> result = mapper.apply(element);
                    if (result == null) {
                        throw new DiwanCollectionsNullFlatMapResultException(
                                (int) Math.min(at, Integer.MAX_VALUE));
                    }
                    return result;
                }
            };
        };
    }

    /**
     * Calls the action on each element as it is pulled, then yields the element unchanged.
     *
     * @param parent the step to read
     * @param action the action called once per element before the element moves on
     * @param <T> the element type
     * @return the tapping step
     */
    static <T> Pipe<T> tapEach(Pipe<T> parent, Consumer<? super T> action) {
        return guard -> {
            PullIterator<T> up = parent.open(guard);
            return new PullIterator<T>(guard) {
                @Override
                boolean advance() {
                    if (!up.hasNext()) {
                        return false;
                    }
                    T element = up.next();
                    action.accept(element);
                    setNext(element);
                    return true;
                }
            };
        };
    }

    /**
     * Yields the whole parent, then the elements of the items. The iterator of the items is
     * requested only after the parent is used up. When the parent is already a concat step,
     * the items are appended to it as one more part, with no nesting.
     *
     * @param parent the step to read
     * @param items the elements to append; a raw {@code AutoCloseable} is never closed
     * @param <T> the element type
     * @return the concatenating step
     */
    static <T> Pipe<T> concat(Pipe<T> parent, Iterable<? extends T> items) {
        if (parent instanceof ConcatPipe<T> concat) {
            List<Iterable<? extends T>> parts = new ArrayList<>(concat.parts.size() + 1);
            parts.addAll(concat.parts);
            parts.add(items);
            return new ConcatPipe<>(concat.base, parts);
        }
        return new ConcatPipe<>(parent, Collections.<Iterable<? extends T>>singletonList(items));
    }

    /**
     * Opens the iterator of an inner iterable and adopts it when it is a pass of our own.
     *
     * @param guard the guard of the outer pass
     * @param part the iterable to read
     * @param <E> the element type
     * @return the iterator of the part
     */
    private static <E> Iterator<? extends E> openInner(
            PassGuard guard, Iterable<? extends E> part) {
        Iterator<? extends E> iterator = part.iterator();
        guard.adoptIfOwn(iterator);
        return iterator;
    }

    /** The concat step: a base step followed by the parts appended to it, kept flat. */
    private static final class ConcatPipe<T> implements Pipe<T> {

        private final Pipe<T> base;
        private final List<Iterable<? extends T>> parts;

        ConcatPipe(Pipe<T> base, List<Iterable<? extends T>> parts) {
            this.base = base;
            this.parts = parts;
        }

        @Override
        public PullIterator<T> open(PassGuard guard) {
            PullIterator<T> up = base.open(guard);
            return new PullIterator<T>(guard) {
                private boolean baseDone;
                private int nextPart;
                private Iterator<? extends T> inner;

                @Override
                boolean advance() {
                    while (true) {
                        if (!baseDone) {
                            if (up.hasNext()) {
                                setNext(up.next());
                                return true;
                            }
                            baseDone = true;
                        }
                        if (inner != null) {
                            if (inner.hasNext()) {
                                setNext(inner.next());
                                return true;
                            }
                            guard.releaseIfOwn(inner);
                            inner = null;
                        }
                        if (nextPart >= parts.size()) {
                            return false;
                        }
                        inner = openInner(guard, parts.get(nextPart++));
                    }
                }
            };
        }
    }
}
