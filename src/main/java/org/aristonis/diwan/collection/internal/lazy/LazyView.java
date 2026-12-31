// --- about start ---
// desc: The lazy chain implementation behind LazyEnumerable: immutable steps over pipes, the
//   public sources the root interface calls, and the one-pass drain, count and stream terminals.
// outline: LazyView(pipe, closeable), from, range, times, empty, drain, abortIfOwn, closeIfOwn,
//   countAll, streamOf,
//   iterator, filter, reject, map, flatMap, tapEach, concat, take, takeLast, skip, takeWhile,
//   takeUntil, skipWhile, skipUntil, keepOpen, zip, zipAll, chunk, sliding, chunkWhile, chunkBy
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.LazyEnumerable;

/**
 * The implementation of {@link LazyEnumerable}. Users never name this class; it is public only
 * because the root interface calls its statics.
 *
 * <p>A view holds a pipe and the source to close, both final, so a view never changes after it
 * is built. Every step returns a new view with the same closeable. {@link #keepOpen()} returns a
 * view whose closeable is {@code null}, and every step built from it carries that setting. Each
 * {@link #iterator()} call opens its own pass, so the pass state never lives in the view.
 *
 * @param <T> the element type
 */
public final class LazyView<T> implements LazyEnumerable<T> {

    private final Pipe<T> pipe;
    private final AutoCloseable closeableOrNull;

    LazyView(Pipe<T> pipe, AutoCloseable closeableOrNull) {
        this.pipe = pipe;
        this.closeableOrNull = closeableOrNull;
    }

    /**
     * Builds a lazy view over an {@code Iterable} and reads nothing. The source is closed at the
     * end of a pass only when the object is an {@code AutoCloseable}, checked on the object and
     * not on its static type. A {@code LazyEnumerable} argument is returned as is.
     *
     * @param source the source to read
     * @param <T>    the element type
     * @return a lazy view over {@code source}
     * @throws NullPointerException if {@code source} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static <T> LazyEnumerable<T> from(Iterable<? extends T> source) {
        Objects.requireNonNull(source, "source");
        if (source instanceof LazyEnumerable<?> lazy) {
            return (LazyEnumerable<T>) lazy;
        }
        AutoCloseable closeable = source instanceof AutoCloseable own ? own : null;
        return new LazyView<>(LazySources.fromIterable(source), closeable);
    }

    /**
     * Builds a lazy view over the integers from {@code from} to {@code to}, both inclusive.
     *
     * @param from the first integer
     * @param to   the last integer
     * @return a lazy view over the range
     */
    public static LazyEnumerable<Integer> range(int from, int to) {
        return new LazyView<>(LazySources.range(from, to), null);
    }

    /**
     * Builds a lazy view of {@code count} elements made by {@code factory}, called with the
     * one-based position, from 1 up to {@code count}.
     *
     * @param count   the number of elements
     * @param factory the function that makes the element at an index
     * @param <T>     the element type
     * @return a lazy view of the made elements
     * @throws NullPointerException if {@code factory} is {@code null}
     */
    public static <T> LazyEnumerable<T> times(int count, IntFunction<? extends T> factory) {
        return new LazyView<>(LazySources.times(count, factory), null);
    }

    /**
     * Builds a lazy view with no elements.
     *
     * @param <T> the element type
     * @return an empty lazy view
     */
    public static <T> LazyEnumerable<T> empty() {
        return new LazyView<>(LazySources.none(), null);
    }

    /**
     * Reads one pass of {@code view} into a new list. A failure of any kind ends the pass and is
     * rethrown; the source is closed at the end of the pass.
     *
     * @param view the view to read
     * @param <T>  the element type
     * @return a new mutable list of the elements, in order
     */
    public static <T> List<T> drain(LazyEnumerable<T> view) {
        return LazyPass.run(view, false, source -> {
            List<T> result = new ArrayList<>();
            for (T element : source) {
                result.add(element);
            }
            return result;
        });
    }

    /**
     * Ends the pass of {@code iterator} after a failure when it is a pass of a Diwan lazy view,
     * so its source is closed. Any other iterator is left untouched, so a raw
     * {@code AutoCloseable} source is never closed.
     *
     * @param iterator an iterator of unknown origin
     * @param failure  the throwable that stopped the caller's loop
     */
    public static void abortIfOwn(Iterator<?> iterator, Throwable failure) {
        PullIterator.abortOwnPass(iterator, failure);
    }

    /**
     * Ends the pass of {@code iterator} after a normal stop when it is a pass of a Diwan lazy
     * view, so its source is closed even when items are left. Any other iterator is left
     * untouched. A pass that already ended stays as it is.
     *
     * @param iterator an iterator of unknown origin
     */
    public static void closeIfOwn(Iterator<?> iterator) {
        PullIterator.closeOwnPass(iterator);
    }

    /**
     * Counts the elements of one pass of {@code view} and keeps none of them. A failure of any
     * kind ends the pass and is rethrown.
     *
     * @param view the view to count
     * @return the number of elements
     */
    public static long countAll(LazyEnumerable<?> view) {
        return LazyPass.run(view, false, source -> {
            long count = 0;
            for (Object ignored : source) {
                count++;
            }
            return count;
        });
    }

    /**
     * Returns a sequential stream over {@code view}. The pass opens at the terminal operation,
     * and closing the stream ends the open pass.
     *
     * @param view the view to stream
     * @param <T>  the element type
     * @return a sequential ordered stream of the elements
     */
    public static <T> Stream<T> streamOf(LazyEnumerable<T> view) {
        AtomicReference<Iterator<T>> opened = new AtomicReference<>();
        return StreamSupport.stream(() -> {
            Iterator<T> it = view.iterator();
            opened.set(it);
            return Spliterators.spliteratorUnknownSize(it, Spliterator.ORDERED);
        }, Spliterator.ORDERED, false).onClose(() -> {
            Iterator<T> it = opened.get();
            if (it != null) {
                PullIterator.closeOwnPass(it);
            }
        });
    }

    @Override
    public Iterator<T> iterator() {
        return pipe.open(new PassGuard(closeableOrNull));
    }

    @Override
    public LazyEnumerable<T> filter(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazyReshaping.filter(pipe, test, true));
    }

    @Override
    public LazyEnumerable<T> reject(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazyReshaping.filter(pipe, test, false));
    }

    @Override
    public <R> LazyEnumerable<R> map(Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return new LazyView<>(LazyReshaping.map(pipe, mapper), closeableOrNull);
    }

    @Override
    public <R> LazyEnumerable<R> flatMap(
            Function<? super T, ? extends Iterable<? extends R>> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return new LazyView<>(LazyReshaping.flatMap(pipe, mapper), closeableOrNull);
    }

    @Override
    public LazyEnumerable<T> tapEach(Consumer<? super T> action) {
        Objects.requireNonNull(action, "action");
        return next(LazyReshaping.tapEach(pipe, action));
    }

    @Override
    public LazyEnumerable<T> concat(Iterable<? extends T> items) {
        Objects.requireNonNull(items, "items");
        return next(LazyReshaping.concat(pipe, items));
    }

    @Override
    public LazyEnumerable<T> take(int count) {
        return next(LazySlicing.take(pipe, count));
    }

    @Override
    public LazyEnumerable<T> takeLast(int count) {
        return next(LazySlicing.takeLast(pipe, count));
    }

    @Override
    public LazyEnumerable<T> skip(int count) {
        return next(LazySlicing.skip(pipe, count));
    }

    @Override
    public LazyEnumerable<T> takeWhile(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazySlicingWhile.takeWhile(pipe, test));
    }

    @Override
    public LazyEnumerable<T> takeUntil(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazySlicingWhile.takeUntil(pipe, test));
    }

    @Override
    public LazyEnumerable<T> skipWhile(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazySlicingWhile.skipWhile(pipe, test));
    }

    @Override
    public LazyEnumerable<T> skipUntil(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return next(LazySlicingWhile.skipUntil(pipe, test));
    }

    @Override
    public <U, R> LazyEnumerable<R> zip(Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return new LazyView<>(LazyZip.zip(pipe, other, combiner), closeableOrNull);
    }

    @Override
    public <U, R> LazyEnumerable<R> zipAll(Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return new LazyView<>(LazyZip.zipAll(pipe, other, combiner), closeableOrNull);
    }

    @Override
    public LazyEnumerable<EnumerableList<T>> chunk(int size) {
        return new LazyView<>(LazyChunking.chunk(pipe, size), closeableOrNull);
    }

    @Override
    public LazyEnumerable<EnumerableList<T>> sliding(int size, int step) {
        return new LazyView<>(LazyChunking.sliding(pipe, size, step), closeableOrNull);
    }

    @Override
    public LazyEnumerable<EnumerableList<T>> chunkWhile(
            BiPredicate<? super T, ? super List<T>> test) {
        Objects.requireNonNull(test, "test");
        return new LazyView<>(LazyChunkWhile.chunkWhile(pipe, test), closeableOrNull);
    }

    @Override
    public LazyEnumerable<EnumerableList<T>> chunkBy(Function<? super T, ?> key) {
        Objects.requireNonNull(key, "key");
        return new LazyView<>(LazyChunkBy.chunkBy(pipe, key), closeableOrNull);
    }

    @Override
    public LazyEnumerable<T> keepOpen() {
        return new LazyView<>(pipe, null);
    }

    private LazyView<T> next(Pipe<T> newPipe) {
        return new LazyView<>(newPipe, closeableOrNull);
    }
}
