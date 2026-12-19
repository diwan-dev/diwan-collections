// --- about start ---
// desc: Opt-in lazy sequence: steps run during one pass over the source, which the pass closes.
// outline: from, range, times, empty, filter, reject, map, flatMap, tapEach, concat, take, skip, takeWhile, takeUntil, skipWhile, skipUntil, keepOpen, lazy, eager, toList, toSet, toMap, groupBy, count, stream, isEmpty, findFirst
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.internal.lazy.LazyView;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * A lazy {@link Enumerable}: each step is recorded when it is called and runs only while a
 * terminal operation reads the sequence.
 *
 * <p>Build a view with {@link #from(Iterable)}, {@link #range(int, int)},
 * {@link #times(int, IntFunction)}, {@link #empty()} or {@link Enumerable#lazy()}. Building a view
 * and adding steps read nothing and call no callback; a {@code null} argument fails at once with a
 * {@link NullPointerException} that names the parameter.
 *
 * <p>A view is not thread safe: a chain, and the iterators taken from it, must not be shared
 * between threads. A view is as re-iterable as its source: each {@link #iterator()} call starts a
 * new pass over the source, so a one-shot source fails on its second pass exactly as it would in
 * a direct loop. Two passes of one view are independent and keep their own state. An
 * {@link AutoCloseable} source is closed by the first pass that ends, so a second pass needs
 * {@link #keepOpen()} or an {@link #eager()} copy.
 *
 * <p>Closing: when the source is an {@link AutoCloseable}, the pass closes it once, when the pass
 * ends. A pass ends at the end of the source, at an early stop such as {@code take}, {@code
 * takeWhile}, {@code takeUntil} or {@link #findFirst()}, and when the source or a callback throws.
 * {@link #keepOpen()} turns this off for the chain. Only the source of the chain itself is closed:
 * an {@link AutoCloseable} passed to {@link #concat(Iterable)}, or returned by the mapper of
 * {@link #flatMap(Function)}, is never closed by the chain, except an inner pass of another
 * {@code LazyEnumerable}, which ends with the outer pass only when this library made that inner
 * view. A for-each loop that breaks out early leaves the source open: close the source with
 * {@code try}-with-resources and call {@link #keepOpen()}, so the chain does not close it a
 * second time. A checked exception from {@code close()}
 * becomes a {@code DiwanCollectionsSourceCloseFailedException} that keeps it as its cause; an
 * unchecked exception or an {@link Error} from {@code close()} passes unchanged, and while another
 * {@link Throwable} is already in flight the close failure is added to it as suppressed.
 *
 * <p>The source is closed at the moment the last needed item is pulled, so the n-th item of
 * {@code take(n)} reaches the caller after the close. An element must therefore not be a live view
 * over the source, such as a row object that reads from an open cursor: copy what the caller needs
 * inside a {@code map} step.
 *
 * <p>A {@link Throwable}, an {@link Error} included, thrown by a callback or by the source ends
 * the pass: the source is closed and the exception is rethrown. A caller that catches it and keeps
 * calling the same iterator sees {@code hasNext()} return {@code false} and a shortened sequence.
 * Catch-and-continue is not supported.
 *
 * <p>{@link #stream()} opens the pass at the terminal operation, and closing the stream ends the
 * pass. A stream that is not closed does not close the source after a short-circuit operation, so
 * use {@code try}-with-resources on the stream, or read with {@link #toList()} or
 * {@link #findFirst()}, which close the source themselves. A failure thrown by a downstream
 * stream operation, such as a {@code map} or {@code forEach} lambda of the {@link Stream}, does
 * not pass through the chain, so the source closes only when the stream is closed.
 *
 * <p>A negative count in {@link #take(int)} or {@link #skip(int)} reads the whole source before
 * the first item is given. A database-backed source pulls every row, and an endless source never
 * returns.
 *
 * <p>Cost of a chain: {@link #concat(Iterable)} on a view built by {@code concat} adds a part to
 * the same step and no call level, so a chain of thousands of {@code concat} calls reads without
 * a stack overflow; a {@code concat} that prepends to a view built by another step nests one
 * level. Every other step adds one call level to each pull, so a chain of very many
 * other steps can overflow the stack.
 *
 * <p>Every member added to this interface after this release is a {@code default} method, so an
 * existing implementation keeps compiling. A class that implements this interface itself must
 * supply the fourteen abstract members ({@link #iterator()} and the thirteen steps), which need
 * the pass state of the hidden implementation;
 * to hand out a lazy view without implementing it, return {@link #from(Iterable)}.
 *
 * @param <T> the element type
 */
public interface LazyEnumerable<T> extends Enumerable<T> {

    /**
     * Wraps a source as a lazy view without reading it.
     *
     * @param source the elements to read in each pass; it is closed by the pass when it is an
     *     {@link AutoCloseable}
     * @param <T> the element type
     * @return a lazy view over the source, or the argument itself when it already is a lazy view
     * @throws NullPointerException if {@code source} is {@code null}
     */
    static <T> LazyEnumerable<T> from(Iterable<? extends T> source) {
        return LazyView.from(source);
    }

    /**
     * Returns the integers from one bound to the other, both included, counting up or down.
     *
     * <p>The range has no size limit and is read one number at a time; {@code range(5, 1)} gives
     * 5, 4, 3, 2, 1 and {@code range(3, 3)} gives 3.
     *
     * @param from the first number
     * @param to the last number
     * @return a lazy view of the numbers, in counting order
     */
    static LazyEnumerable<Integer> range(int from, int to) {
        return LazyView.range(from, to);
    }

    /**
     * Returns the results of calling a factory with {@code 1} up to {@code count}.
     *
     * <p>The factory runs while the view is read, once per position and in order. A
     * {@code count} below one gives an empty view.
     *
     * @param count the number of elements
     * @param factory the function that gives the element for a one-based position
     * @param <T> the element type
     * @return a lazy view of {@code factory(1)} up to {@code factory(count)}
     * @throws NullPointerException if {@code factory} is {@code null}, also when {@code count} is
     *     below one
     */
    static <T> LazyEnumerable<T> times(int count, IntFunction<? extends T> factory) {
        return LazyView.times(count, factory);
    }

    /**
     * Returns a lazy view with no elements.
     *
     * @param <T> the element type
     * @return an empty lazy view
     */
    static <T> LazyEnumerable<T> empty() {
        return LazyView.empty();
    }

    /**
     * Keeps the elements that pass a test.
     *
     * <p>Read rule: reads the parent one element at a time while the view is read; the test runs
     * once per element, in order, and nothing is read before the first element is asked for.
     *
     * @param test the predicate an element must satisfy
     * @return a new lazy view of the accepted elements
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> filter(Predicate<? super T> test);

    /**
     * Drops the elements that pass a test.
     *
     * <p>Read rule: reads the parent one element at a time while the view is read; the test runs
     * once per element, in order, and nothing is read before the first element is asked for.
     *
     * @param test the predicate that marks the elements to drop
     * @return a new lazy view of the elements that fail the test
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> reject(Predicate<? super T> test);

    /**
     * Transforms every element.
     *
     * <p>Read rule: reads the parent one element at a time while the view is read; the mapper
     * runs once per element, in order, and a {@code null} result is kept as an element.
     *
     * @param mapper the function that gives the new element
     * @param <R> the new element type
     * @return a new lazy view of the mapped elements
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    <R> LazyEnumerable<R> map(Function<? super T, ? extends R> mapper);

    /**
     * Replaces every element by the elements of an iterable, in order.
     *
     * <p>Read rule: reads the parent one element at a time while the view is read, and reads each
     * returned iterable only when the elements before it are used up. A returned iterable is not
     * closed by the chain, except an inner lazy view, which ends with the outer pass. A
     * {@code null} element inside a returned iterable is kept.
     *
     * @param mapper the function that gives the iterable of an element
     * @param <R> the new element type
     * @return a new lazy view of all the returned elements
     * @throws NullPointerException if {@code mapper} is {@code null}
     * @throws org.aristonis.diwan.collection.exception.DiwanCollectionsNullFlatMapResultException
     *     when the view is read and {@code mapper} returns {@code null} for an element
     */
    <R> LazyEnumerable<R> flatMap(Function<? super T, ? extends Iterable<? extends R>> mapper);

    /**
     * Runs an action on every element as it passes, and gives the element on unchanged.
     *
     * <p>Read rule: reads the parent one element at a time while the view is read; the action
     * runs once per element that is pulled, in order, so an element that is never pulled gets no
     * action.
     *
     * @param action the action to run on each element
     * @return a new lazy view of the same elements
     * @throws NullPointerException if {@code action} is {@code null}
     */
    LazyEnumerable<T> tapEach(Consumer<? super T> action);

    /**
     * Appends the elements of an iterable after the elements of this view.
     *
     * <p>Read rule: reads the parent to its end first, then the items, and reads the items only
     * when the parent is used up. The items are never closed by the chain, except an inner lazy
     * view, which ends with the outer pass. {@code concat} on a view built by {@code concat} adds
     * one part and no call level.
     *
     * @param items the elements to append, read in each pass
     * @return a new lazy view of the elements of this view and then the items
     * @throws NullPointerException if {@code items} is {@code null}
     */
    LazyEnumerable<T> concat(Iterable<? extends T> items);

    /**
     * Keeps the first elements, or the last ones for a negative count.
     *
     * <p>Read rule: a positive count reads exactly that many elements and never asks the source
     * for one more; a count of zero never opens the source. A negative count reads the whole
     * source before the first element is given and keeps only the last {@code -count} elements,
     * so a database source pulls every row and an endless source never returns. A Kotlin caller
     * gets the last elements here, not an exception.
     *
     * @param count the number of elements to keep; negative keeps the last {@code -count}
     * @return a new lazy view of the kept elements, in source order
     */
    LazyEnumerable<T> take(int count);

    /**
     * Drops the first elements, or keeps only the last ones for a negative count.
     *
     * <p>Read rule: a positive count reads and discards that many elements, then gives the rest
     * as they come. A negative count reads the whole source before the first element is given and
     * keeps only the last {@code -count} elements, in source order, so a database source pulls
     * every row and an endless source never returns.
     *
     * @param count the number of elements to drop; negative keeps only the last {@code -count}
     * @return a new lazy view of the remaining elements, in source order
     */
    LazyEnumerable<T> skip(int count);

    /**
     * Keeps the elements before the first one that fails a test.
     *
     * <p>Read rule: reads the parent one element at a time and stops at the first element that
     * fails the test, without reading further; the failing element is dropped.
     *
     * @param test the predicate the leading elements must satisfy
     * @return a new lazy view of the leading elements that satisfy the test
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> takeWhile(Predicate<? super T> test);

    /**
     * Keeps the elements before the first one that passes a test.
     *
     * <p>Read rule: reads the parent one element at a time and stops at the first element that
     * passes the test, without reading further; that element is dropped.
     *
     * @param test the predicate that marks the stopping element
     * @return a new lazy view of the elements before the first one that passes the test
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> takeUntil(Predicate<? super T> test);

    /**
     * Drops the leading elements that pass a test.
     *
     * <p>Read rule: reads the parent one element at a time while the test holds, drops those
     * elements, then gives the first failing element and the rest as they come, without testing
     * them again.
     *
     * @param test the predicate the dropped leading elements satisfy
     * @return a new lazy view starting at the first element that fails the test
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> skipWhile(Predicate<? super T> test);

    /**
     * Drops the elements before the first one that passes a test.
     *
     * <p>Read rule: reads the parent one element at a time until the test passes, drops those
     * elements, then gives the passing element and the rest as they come, without testing them
     * again.
     *
     * @param test the predicate that marks the first element to keep
     * @return a new lazy view starting at the first element that passes the test
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<T> skipUntil(Predicate<? super T> test);

    /**
     * Turns off the automatic close of the source for this chain.
     *
     * <p>Read rule: reads nothing and changes no element; each later step of the new chain keeps
     * the setting, and the caller closes the source after the last pass.
     *
     * @return a new lazy view over the same steps that never closes its source
     */
    LazyEnumerable<T> keepOpen();

    /**
     * Returns this view.
     *
     * @return this lazy view, unchanged
     */
    @Override
    default LazyEnumerable<T> lazy() {
        return this;
    }

    /**
     * Reads the view to its end into an independent read-only list.
     *
     * <p>Read rule: reads one pass to the end, keeps every element including {@code null}, and
     * closes the source once. If the source or a callback throws, the pass closes the source and
     * rethrows.
     *
     * @return a new read-only list of all the elements, in order
     */
    default EnumerableList<T> eager() {
        return ListBridge.keeping(LazyView.drain(this));
    }

    /**
     * Reads the view to its end into an unmodifiable list.
     *
     * @return a new unmodifiable list in order; it keeps {@code null} elements
     */
    @Override
    default List<T> toList() {
        return Collections.unmodifiableList(LazyView.drain(this));
    }

    /**
     * Reads the view to its end into an unmodifiable set.
     *
     * <p>The source is closed before any {@code hashCode} or {@code equals} of an element runs.
     *
     * @return a new unmodifiable set in first-seen order; it keeps one {@code null} if present
     */
    @Override
    default Set<T> toSet() {
        return eager().toSet();
    }

    /**
     * Reads the view to its end into an unmodifiable map of elements by key.
     *
     * <p>The source is closed before the key function runs.
     *
     * @param key the function that gives the key of an element
     * @param <K> the key type
     * @return a new unmodifiable map in first-seen key order
     * @throws NullPointerException if {@code key} is {@code null}
     */
    @Override
    default <K> Map<K, T> toMap(Function<? super T, ? extends K> key) {
        return eager().toMap(key);
    }

    /**
     * Reads the view to its end into an unmodifiable map of values by key.
     *
     * <p>The source is closed before the key and value functions run.
     *
     * @param key the function that gives the key of an element
     * @param value the function that gives the value of an element
     * @param <K> the key type
     * @param <V> the value type
     * @return a new unmodifiable map in first-seen key order
     * @throws NullPointerException if {@code key} or {@code value} is {@code null}
     */
    @Override
    default <K, V> Map<K, V> toMap(Function<? super T, ? extends K> key,
            Function<? super T, ? extends V> value) {
        return eager().toMap(key, value);
    }

    /**
     * Reads the view to its end and groups the elements by a function of each element.
     *
     * <p>The source is closed before the key function runs.
     *
     * @param key the function that gives the group key of an element; it may return {@code null}
     * @param <K> the key type
     * @return a new read-only map of read-only lists, in first-seen key order
     * @throws NullPointerException if {@code key} is {@code null}
     */
    @Override
    default <K> EnumerableMap<K, EnumerableList<T>> groupBy(
            Function<? super T, ? extends K> key) {
        return eager().groupBy(key);
    }

    /**
     * Counts the elements without keeping them.
     *
     * <p>Read rule: reads one pass to the end and closes the source once, also when the source or
     * a callback throws.
     *
     * @return the number of elements
     */
    @Override
    default long count() {
        return LazyView.countAll(this);
    }

    /**
     * Returns the elements as a sequential stream that opens its pass at the terminal operation.
     *
     * <p>Nothing is read, and the source is not asked for an iterator, until a terminal operation
     * starts. Closing the stream ends the open pass and closes the source; a short-circuit
     * operation on a stream that is never closed leaves the source open. A failure thrown by a
     * downstream stream operation does not pass through the chain, so the source closes only when
     * the stream is closed.
     *
     * @return a sequential stream over the elements, in order
     */
    @Override
    default Stream<T> stream() {
        return LazyView.streamOf(this);
    }

    /**
     * Tells whether the view has no elements, reading at most one.
     *
     * <p>Read rule: pulls at most one element and closes the source once.
     *
     * @return {@code true} when the view has no elements
     */
    @Override
    default boolean isEmpty() {
        return !take(1).iterator().hasNext();
    }

    /**
     * Returns the first element, reading at most one.
     *
     * <p>Read rule: pulls at most one element and closes the source once. A {@code null} first
     * element gives an empty result, because an {@link Optional} cannot hold {@code null}.
     *
     * @return the first element, or an empty optional when there is none or it is {@code null}
     */
    @Override
    default Optional<T> findFirst() {
        Iterator<T> iterator = take(1).iterator();
        return iterator.hasNext() ? Optional.ofNullable(iterator.next()) : Optional.empty();
    }
}
