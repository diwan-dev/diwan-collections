// --- about start ---
// desc: Opt-in lazy sequence: steps run during one pass over the source, which the pass closes.
// outline: from, range, times, empty, filter, reject, where, whereNull, whereNotNull, whereIn,
//   whereNotIn, whereBetween, whereNotBetween, whereInstanceOf, map, flatMap, tapEach, concat,
//   take, takeLast, skip, takeWhile, takeUntil, skipWhile, skipUntil, keepOpen, zip, zipAll,
//   chunk, sliding, chunkWhile, chunkBy, lazy, eager, toList, toSet, toMap, groupBy, count, stream,
//   isEmpty, findFirst, firstOrFail, sole, containsWhere, every, search, sum, sumDouble,
//   sumDecimal, avg, min, max, reduce, implode, join
// --- about end ---
package org.aristonis.diwan.collection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.exception.DiwanCollectionsCountTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSumOverflowException;
import org.aristonis.diwan.collection.internal.KeyPredicates;
import org.aristonis.diwan.collection.internal.lazy.LazyFinders;
import org.aristonis.diwan.collection.internal.lazy.LazyFolds;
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
 * second time. A checked exception from {@code close()} becomes a
 * {@code DiwanCollectionsSourceCloseFailedException} that keeps it as its cause; an unchecked
 * exception or an {@link Error} from {@code close()} passes unchanged, and while another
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
 * <p>{@link #takeLast(int)} reads the whole source before the first item is given. A
 * database-backed source pulls every row, and an endless source never returns.
 *
 * <p>Cost of a chain: {@link #concat(Iterable)} on a view built by {@code concat} adds a part to
 * the same step and no call level, so a chain of thousands of {@code concat} calls reads without
 * a stack overflow; a {@code concat} that prepends to a view built by another step nests one
 * level. Every other step adds one call level to each pull, so a chain of very many
 * other steps can overflow the stack.
 *
 * <p>A class that implements this interface itself must supply the twenty-one abstract members
 * ({@link #iterator()} and the twenty steps), which need the pass state of the hidden
 * implementation; to hand out a lazy view without implementing it, return
 * {@link #from(Iterable)}.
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
     * Keeps the elements whose key equals a value.
     *
     * <p>The key of each element is compared with the value by {@link Objects#equals(Object,
     * Object)}, so values of different types never match: an {@link Integer} {@code 5} does not
     * equal a {@link Long} {@code 5L}. A {@code null} value keeps the elements whose key is
     * {@code null}.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @param value the value the key must equal, or {@code null} to match a {@code null} key
     * @return a new lazy view of the matching elements
     * @throws NullPointerException if {@code key} is {@code null}; the check runs when this is
     *     called, before any element is read
     */
    default LazyEnumerable<T> where(Function<? super T, ?> key, Object value) {
        return filter(KeyPredicates.<T>equalTo(key, value));
    }

    /**
     * Keeps the elements whose key is {@code null}.
     *
     * <p>Only {@code null} counts: {@code 0}, an empty text, {@code false} and an empty list are
     * not {@code null}.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @return a new lazy view of the elements with a {@code null} key
     * @throws NullPointerException if {@code key} is {@code null}; the check runs when this is
     *     called, before any element is read
     */
    default LazyEnumerable<T> whereNull(Function<? super T, ?> key) {
        return filter(KeyPredicates.<T>isNull(key));
    }

    /**
     * Drops the {@code null} elements.
     *
     * <p>Only {@code null} counts: {@code 0}, an empty text, {@code false} and an empty list are
     * kept.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; nothing is read before the first
     * element is asked for.
     *
     * @return a new lazy view of the elements that are not {@code null}
     */
    default LazyEnumerable<T> whereNotNull() {
        return filter(Objects::nonNull);
    }

    /**
     * Keeps the elements whose key is not {@code null}.
     *
     * <p>This is the exact complement of {@link #whereNull(Function)} for the same key function.
     * {@code 0}, an empty text, {@code false} and an empty list are not {@code null}, so they are
     * kept.
     *
     * <p>Read rule: the same as {@link #reject(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @return a new lazy view of the elements with a key that is not {@code null}
     * @throws NullPointerException if {@code key} is {@code null}; the check runs when this is
     *     called, before any element is read
     */
    default LazyEnumerable<T> whereNotNull(Function<? super T, ?> key) {
        return reject(KeyPredicates.<T>isNull(key));
    }

    /**
     * Keeps the elements whose key is one of the given values.
     *
     * <p>The key of each element is compared with the values by {@code equals}, so values of
     * different types never match. A {@code null} in the values matches an element whose key is
     * {@code null}. The values are copied when this method is called, not when the view is first
     * read, so a later change to the caller's collection does not change the result; a values
     * element whose {@code hashCode} changes after the call gives an unspecified result. The
     * copy is made once, when this is called, and the view keeps it for as long as the view is
     * kept. Matching uses only {@code equals} and {@code hashCode}; the rule of the given
     * collection, such as a sorted set's comparator or an identity set, is not used.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @param values the values the key may equal; may hold {@code null}
     * @return a new lazy view of the matching elements
     * @throws NullPointerException if {@code key} or {@code values} is {@code null}; the check
     *     runs when this is called, before any element is read
     */
    default LazyEnumerable<T> whereIn(Function<? super T, ?> key, Collection<?> values) {
        return filter(KeyPredicates.<T>in(key, values));
    }

    /**
     * Keeps the elements whose key is not one of the given values.
     *
     * <p>This is the exact complement of {@link #whereIn(Function, Collection)} for the same key
     * function and values, so an element whose key is {@code null} is kept unless the values hold
     * {@code null}. The values are compared by {@code equals} and copied when this method is
     * called, not when the view is first read; a values element whose {@code hashCode} changes
     * after the call gives an unspecified result. The copy is made once, when this is called, and
     * the view keeps it for as long as the view is kept. Matching uses only {@code equals} and
     * {@code hashCode}; the rule of the given collection, such as a sorted set's comparator or an
     * identity set, is not used.
     *
     * <p>Read rule: the same as {@link #reject(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @param values the values the key must not equal; may hold {@code null}
     * @return a new lazy view of the other elements
     * @throws NullPointerException if {@code key} or {@code values} is {@code null}; the check
     *     runs when this is called, before any element is read
     */
    default LazyEnumerable<T> whereNotIn(Function<? super T, ?> key, Collection<?> values) {
        return reject(KeyPredicates.<T>in(key, values));
    }

    /**
     * Keeps the elements whose key lies between two bounds, both included.
     *
     * <p>The key result {@code r} is between when {@code r.compareTo(from) >= 0} and
     * {@code r.compareTo(to) <= 0}; the range is inclusive and compared with
     * {@code compareTo} of the key result, never of a bound, and {@code to} is not compared when
     * {@code r} is below {@code from}. An element whose key is {@code null} is never between, so
     * it is dropped. If {@code from} is greater than {@code to} nothing is between. A
     * {@link String} key compares by {@link String#compareTo(String)}. An exception from
     * {@code compareTo}, such as a {@link ClassCastException} from a key of another type than the
     * bounds, reaches the caller unchanged and the pass closes the source. The {@code compareTo}
     * of the key must be a consistent order, or the result is unspecified.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @param from the lowest key that is kept, included
     * @param to the highest key that is kept, included
     * @param <C> the key type, comparable with itself or a supertype
     * @return a new lazy view of the elements whose key is between
     * @throws NullPointerException if {@code key}, {@code from} or {@code to} is {@code null};
     *     the message names the first of them in that order, and the check runs when this is
     *     called, before any element is read
     */
    default <C extends Comparable<? super C>> LazyEnumerable<T> whereBetween(
            Function<? super T, ? extends C> key, C from, C to) {
        return filter(KeyPredicates.<T, C>between(key, from, to));
    }

    /**
     * Keeps the elements whose key does not lie between two bounds.
     *
     * <p>This keeps exactly the elements that {@link #whereBetween(Function, Comparable,
     * Comparable)} drops for the same key function and bounds, so an element whose key is
     * {@code null} is kept, and if {@code from} is greater than {@code to} every element is
     * kept. The bounds are included in the range, so a key equal to {@code from} or to
     * {@code to} is dropped. Only the key result is asked to compare, and its {@code compareTo}
     * must be a consistent order, or the result is unspecified.
     *
     * <p>Read rule: the same as {@link #reject(Predicate)}; the key function runs once per
     * element, in order, and nothing is read before the first element is asked for. A
     * {@code null} element is passed to the key function like any other.
     *
     * @param key the function that gives the key of an element
     * @param from the lowest key that is dropped, included
     * @param to the highest key that is dropped, included
     * @param <C> the key type, comparable with itself or a supertype
     * @return a new lazy view of the other elements
     * @throws NullPointerException if {@code key}, {@code from} or {@code to} is {@code null};
     *     the message names the first of them in that order, and the check runs when this is
     *     called, before any element is read
     */
    default <C extends Comparable<? super C>> LazyEnumerable<T> whereNotBetween(
            Function<? super T, ? extends C> key, C from, C to) {
        return reject(KeyPredicates.<T, C>between(key, from, to));
    }

    /**
     * Keeps the elements that are instances of a class, as a view of that class.
     *
     * <p>A subclass or an implementation of the class matches. A {@code null} element is
     * dropped, and a primitive class such as {@code int.class} matches nothing; use
     * {@code Integer.class}. A {@code Class<?>} variable binds to this form, not to
     * {@link #whereInstanceOf(Class[])}. A bare {@code null} argument matches both overloads and
     * does not compile; cast it to choose one.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; each element is tested once, in
     * order, and nothing is read before the first element is asked for.
     *
     * @param type the class an element must be an instance of
     * @param <R> the new element type
     * @return a new lazy view of the matching elements as {@code R}
     * @throws NullPointerException if {@code type} is {@code null}; the message is
     *     {@code type}, and the check runs when this is called, before any element is read
     */
    default <R> LazyEnumerable<R> whereInstanceOf(Class<R> type) {
        Objects.requireNonNull(type, "type");
        return filter(type::isInstance).map(type::cast);
    }

    /**
     * Keeps the elements that are instances of any of the given classes.
     *
     * <p>The view keeps the element type {@code T}. A call with no classes gives an empty view.
     * A {@code null} element is dropped, and a primitive class such as {@code int.class}
     * matches nothing. The array is copied when this is called.
     *
     * <p>Read rule: the same as {@link #filter(Predicate)}; each element is tested once, in
     * order, and nothing is read before the first element is asked for.
     *
     * @param types the classes an element may be an instance of
     * @return a new lazy view of the matching elements
     * @throws NullPointerException if {@code types} or one of its elements is {@code null}; the
     *     message is {@code types}, and the check runs when this is called, before any element
     *     is read
     */
    default LazyEnumerable<T> whereInstanceOf(Class<?>... types) {
        return filter(KeyPredicates.<T>instanceOfAny(types));
    }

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
     * Keeps the first elements, up to a count.
     *
     * <p>Read rule: reads at most that many elements and never asks the source for one more. A
     * count of zero never opens the source. For the elements at the end, use
     * {@link #takeLast(int)}.
     *
     * @param count the most elements to keep, at least zero
     * @return a new lazy view of the first elements, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero, when the step
     *     is built
     */
    LazyEnumerable<T> take(int count);

    /**
     * Keeps the last elements, up to a count.
     *
     * <p>Read rule: reads the whole source before the first element is given and holds at most
     * {@code count} elements, so a database source pulls every row and an endless source never
     * returns. A count of zero never opens the source.
     *
     * @param count the most elements to keep, at least zero
     * @return a new lazy view of the last elements, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero, when the step
     *     is built
     */
    LazyEnumerable<T> takeLast(int count);

    /**
     * Drops the first elements, up to a count.
     *
     * <p>Read rule: reads and discards that many elements, then gives the rest as they come.
     *
     * @param count the number of elements to drop, at least zero
     * @return a new lazy view of the remaining elements, in source order
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero, when the step
     *     is built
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
     * Pairs each element with the element of another iterable at the same position and combines
     * the two, up to the end of the shorter side.
     *
     * <p>The view ends when either side is used up, so the extra elements of the longer side are
     * left out and one side may be endless. Kotlin's {@code zip} also stops at the shorter side; a
     * Kotlin caller of a lazy view binds to this member. To keep the extra elements, use
     * {@link #zipAll(Iterable, BiFunction)}.
     *
     * <p>Read rule: building the step reads nothing. The other iterable is opened at the first
     * pull, read once per pass and never copied, so a change to it before the pass starts is
     * seen. In each round this view is asked first, and the other side only when this view has an
     * element. So when the other side is shorter, one extra element of this view is read and
     * dropped. The other iterable is never closed by the chain, except an inner lazy view, which
     * ends with the outer pass. The rule is: do not zip two passes of one closeable source,
     * because the first pass to end closes it; use {@link #sliding(int)} with a size of 2 for
     * neighbours, or call {@link #keepOpen()}.
     *
     * @param other the elements to pair with, read once in each pass
     * @param combiner the function that combines an element and its partner
     * @param <U> the element type of the other iterable
     * @param <R> the combined element type
     * @return a new lazy view of the combined elements, as long as the shorter side
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    <U, R> LazyEnumerable<R> zip(Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner);

    /**
     * Pairs each element with the element of another iterable at the same position and combines
     * the two, up to the end of the longer side.
     *
     * <p>The view runs until both sides are used up. The shorter side pads with null, so the
     * combiner sees a {@code null} for each missing element. To stop at the shorter side, use
     * {@link #zip(Iterable, BiFunction)}.
     *
     * <p>Read rule: the same as {@link #zip(Iterable, BiFunction)}, except that in each round
     * every side that is not finished is asked once, and a finished side is never asked again.
     *
     * @param other the elements to pair with, read once in each pass
     * @param combiner the function that combines an element and its partner; it gets a
     *     {@code null} for the side that is shorter
     * @param <U> the element type of the other iterable
     * @param <R> the combined element type
     * @return a new lazy view of the combined elements, as long as the longer side
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    <U, R> LazyEnumerable<R> zipAll(Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner);

    /**
     * Splits the view into lists of a fixed size; the last list may be shorter.
     *
     * <p>Read rule: reads exactly {@code size} elements before it gives a chunk and never asks the
     * source for an element beyond the chunk it hands out, so {@code chunk(5)} followed by
     * {@code take(3)} pulls 15 elements. The chain is as re-iterable as its source, and the source
     * is closed only as the class description says.
     *
     * @param size the number of elements in each chunk
     * @return a new lazy view of read-only lists, in source order
     * @throws DiwanCollectionsSizeTooSmallException with code {@code SIZE_TOO_SMALL} if
     *     {@code size} is below one, when the step is built
     */
    LazyEnumerable<EnumerableList<T>> chunk(int size);

    /**
     * Gives overlapping windows of a fixed size, moving one element at a time.
     *
     * <p>Read rule: same as {@link #sliding(int, int)} with a step of 1; {@code sliding(2)} pulls
     * 2 elements for the first window and one more for each next window.
     *
     * @param size the number of elements in each window
     * @return a new lazy view of read-only lists, in source order
     * @throws DiwanCollectionsSizeTooSmallException with code {@code SIZE_TOO_SMALL} if
     *     {@code size} is below one, when the step is built
     */
    default LazyEnumerable<EnumerableList<T>> sliding(int size) {
        return sliding(size, 1);
    }

    /**
     * Gives windows of a fixed size, each starting a step after the one before.
     *
     * <p>Read rule: a window is given as soon as it is full, and the elements between two windows
     * are read on the next pull, not before; {@code sliding(3, 5)} followed by {@code take(3)}
     * pulls 13 elements. Each window is a copy. The chain is as re-iterable as its source, and the
     * source is closed only as the class description says.
     *
     * @param size the number of elements in each window
     * @param step the distance between the starts of two windows
     * @return a new lazy view of read-only lists, in source order
     * @throws DiwanCollectionsSizeTooSmallException with code {@code SIZE_TOO_SMALL} if
     *     {@code size} is below one, when the step is built
     * @throws DiwanCollectionsStepTooSmallException with code {@code STEP_TOO_SMALL} if
     *     {@code step} is below one, when the step is built
     */
    LazyEnumerable<EnumerableList<T>> sliding(int size, int step);

    /**
     * Splits the view into runs, starting a new run where a test refuses the next element.
     *
     * <p>Read rule: reads one element, tests it against the run so far, and gives a run only when
     * the test refuses an element or the source ends: one look-ahead and each element read once.
     * The run passed to the test is a live read-only view of the run being built, so the test
     * must not keep it. A run is held whole until it ends, so memory grows with the longest run,
     * and a source with an always-true test holds every element. An endless source never ends
     * under an always-true test.
     *
     * @param test the test of the next element and the run so far; it returns {@code true} to
     *     keep the element in the run
     * @return a new lazy view of read-only lists, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     */
    LazyEnumerable<EnumerableList<T>> chunkWhile(
            BiPredicate<? super T, ? super List<T>> test);

    /**
     * Splits the view into runs of adjacent elements whose keys are equal.
     *
     * <p>Read rule: reads one element, takes its key once, and gives a run only when the key of
     * the next element differs or the source ends: one look-ahead, the key called once per
     * element in each pass, and the source closed once. The state of a pass (the key of the
     * previous element and the element held back) belongs to that pass alone, so two passes over
     * the same view never share it. Keys are compared with {@link Objects#equals(Object, Object)}:
     * two {@code null} keys are equal, two {@code NaN} keys are equal, {@code 0.0} and
     * {@code -0.0} differ, and {@code BigDecimal} values of different scale differ. Arrays compare
     * by identity, so two arrays with equal contents are different keys; for a composite key, use
     * a List, for example {@code Arrays.asList(a, b)}, and avoid {@code List.of} when a part can
     * be {@code null}. A run is held whole until it ends, so memory grows with the longest run,
     * and a source whose elements all have one key holds every element. An endless source with
     * one key never ends.
     *
     * @param key the function that gives the key of an element; the result may be {@code null}
     * @return a new lazy view of read-only lists, in source order
     * @throws NullPointerException if {@code key} is {@code null}, when the step is built
     */
    LazyEnumerable<EnumerableList<T>> chunkBy(Function<? super T, ?> key);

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
     * <p>A {@code null} function is refused before the source opens. The source is closed before
     * the key and value functions run.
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
     * <p>A {@code null} function is refused before the source opens. The source is closed before
     * the key function runs.
     *
     * @param key the function that gives the group key of an element; it may return {@code null}
     * @param <K> the key type
     * @return a new read-only map of read-only lists, in first-seen key order
     * @throws NullPointerException if {@code key} is {@code null}
     */
    @Override
    default <K> EnumerableMap<K, EnumerableList<T>> groupBy(
            Function<? super T, ? extends K> key) {
        Objects.requireNonNull(key, "key");
        return eager().groupBy(key);
    }

    /**
     * Reads the view to its end and groups the values a function gives for each element by the
     * key another function gives.
     *
     * <p>The source is closed before the key and value functions run.
     *
     * @param key the function that gives the group key of an element; it may return {@code null}
     * @param value the function that gives the value stored for an element; it may return
     *     {@code null}
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of read-only lists, in first-seen key order
     * @throws NullPointerException if {@code key} or {@code value} is {@code null}
     */
    @Override
    default <K, V> EnumerableMap<K, EnumerableList<V>> groupBy(
            Function<? super T, ? extends K> key, Function<? super T, ? extends V> value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return eager().groupBy(key, value);
    }

    /**
     * Counts the elements without keeping them.
     *
     * <p>Read rule: reads one pass to the end and closes the source once, also when the source or
     * a callback throws. An endless source never ends.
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

    /**
     * Returns the first element that passes a test.
     *
     * <p>Read rule: stops at the first match and closes the source once; with no match it reads
     * to the end, so an endless source never returns. A matching {@code null} element gives an
     * empty result, because an {@link Optional} cannot hold {@code null}. The pass uses one
     * iterator, which costs one call level per step in the chain.
     *
     * @param test the test applied to each element
     * @return the first matching element, or an empty optional when none matches
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     */
    default Optional<T> findFirst(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return filter(test).findFirst();
    }

    /**
     * Returns the first element, failing when the view is empty.
     *
     * <p>Read rule: pulls at most one element and closes the source once. A stored {@code null}
     * first element is returned.
     *
     * @return the first element, which may be {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if the view
     *     has no element; a failure of {@code close()} is added to it as suppressed and may carry
     *     the source's own text
     */
    default T firstOrFail() {
        return LazyFinders.firstOrFail(this);
    }

    /**
     * Returns the first element that passes a test, failing when none does.
     *
     * <p>Read rule: stops at the first match and closes the source once; with no match it reads
     * to the end, so an endless source never returns. A matching {@code null} element counts as a
     * match.
     *
     * @param test the test applied to each element
     * @return the first matching element, which may be {@code null}
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element
     *     matches; a failure of {@code close()} is added to it as suppressed and may carry the
     *     source's own text
     */
    default T firstOrFail(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return LazyFinders.firstOrFail(filter(test));
    }

    /**
     * Returns the only element, failing unless the view has exactly one.
     *
     * <p>Read rule: stops at the second element and closes the source once; otherwise it reads to
     * the end, so an endless source throws at the second element. A stored {@code null} element
     * counts.
     *
     * <p>The count in the exception is the number found before the search stopped, which for this
     * lazy form is 2.
     *
     * @return the only element, which may be {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if the view
     *     is empty
     * @throws DiwanCollectionsMultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND}
     *     if the view has a second element; a failure of {@code close()} is added to either
     *     exception as suppressed and may carry the source's own text
     */
    default T sole() {
        return LazyFinders.sole(this);
    }

    /**
     * Returns the only element that passes a test, failing unless exactly one does.
     *
     * <p>Read rule: stops at the second match and closes the source once; with fewer matches it
     * reads to the end, so an endless source never returns. A matching {@code null} element counts
     * as a match.
     *
     * <p>The count in the exception is the number found before the search stopped, which for this
     * lazy form is 2.
     *
     * @param test the test applied to each element
     * @return the only matching element, which may be {@code null}
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element
     *     matches
     * @throws DiwanCollectionsMultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND}
     *     if a second element matches; a failure of {@code close()} is added to either exception
     *     as suppressed and may carry the source's own text
     */
    default T sole(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return LazyFinders.sole(filter(test));
    }

    /**
     * Tells whether any element passes a test.
     *
     * <p>Read rule: stops at the first match and closes the source once; with no match it reads
     * to the end, so an endless source never returns. A {@code null} element is passed to the
     * test.
     *
     * @param test the test applied to each element
     * @return {@code true} when an element passes; {@code false} for an empty view
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     */
    default boolean containsWhere(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return !filter(test).isEmpty();
    }

    /**
     * Tells whether every element passes a test.
     *
     * <p>Read rule: stops at the first refusal and closes the source once; when none refuses it
     * reads to the end, so an endless source never returns. An empty view gives {@code true}.
     *
     * @param test the test applied to each element
     * @return {@code true} when no element fails the test
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     */
    default boolean every(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return reject(test).isEmpty();
    }

    /**
     * Finds the position of the first element that passes a test.
     *
     * <p>The result is a position in the view after any earlier step, counted from zero; it is
     * not a key of the source. Use {@code isPresent()}, {@code orElse(long)} or
     * {@code getAsLong()} on the {@link OptionalLong}.
     *
     * <p>Read rule: stops at the first match and closes the source once; with no match it reads
     * to the end, so an endless source never returns.
     *
     * @param test the test applied to each element
     * @return the position as an {@link OptionalLong}, empty when none matches
     * @throws NullPointerException if {@code test} is {@code null}; nothing is read
     */
    default OptionalLong search(Predicate<? super T> test) {
        return LazyFinders.search(this, test);
    }

    /**
     * Adds the long value of every element, in order.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. The arithmetic is exact: a running total may pass the long range and
     * come back, and only the exact total is checked after every element was read. An empty view
     * gives 0. A {@code null} element reaches the callback. A close failure in the middle of the
     * pass does not stop it: the rest is read first and the failure surfaces at the end.
     *
     * <p>Kotlin: a Kotlin {@code sum()} has no parameter, so {@code view.sum()} still calls
     * Kotlin's and {@code view.sum { ... }} calls this member; no call binds to the wrong one.
     *
     * @param value the function that gives the long value of one element
     * @return the exact total, or 0 for an empty view
     * @throws NullPointerException if {@code value} is {@code null}; nothing is read
     * @throws DiwanCollectionsSumOverflowException with code {@code SUM_OVERFLOW} if the exact
     *     total is outside the long range; a failure of {@code close()} is added to it as
     *     suppressed
     */
    default long sum(ToLongFunction<? super T> value) {
        return LazyFolds.sum(this, value);
    }

    /**
     * Adds the double value of every element, in order.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. An empty view gives 0.0. A {@code null} element reaches the
     * callback. A close failure in the middle of the pass does not stop it: the rest is read
     * first and the failure surfaces at the end.
     *
     * @param value the function that gives the double value of one element
     * @return the total, or 0.0 for an empty view
     * @throws NullPointerException if {@code value} is {@code null}; nothing is read
     */
    default double sumDouble(ToDoubleFunction<? super T> value) {
        return LazyFolds.sumDouble(this, value);
    }

    /**
     * Adds the decimal value of every element and rounds the total half up at a scale.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. The values are added exactly and the total is rounded once at the
     * end. An empty view gives zero at the scale. A {@code null} element reaches the callback; a
     * {@code null} value from the callback fails with {@code NULL_CALLBACK_RESULT} and the pass
     * ends. A scale below 0 fails with {@code SCALE_TOO_SMALL} before the source is read; scale
     * 0 is accepted. The scale is not capped: a huge scale may take long or exhaust memory.
     * A close failure in the middle of the pass does not stop it: the rest is read first and
     * the failure surfaces at the end.
     *
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @return the total at the scale
     * @throws NullPointerException if {@code value} is {@code null}; nothing is read
     * @throws DiwanCollectionsScaleTooSmallException with code {@code SCALE_TOO_SMALL} if
     *     {@code scale} is below 0
     * @throws DiwanCollectionsNullCallbackResultException with code
     *     {@code NULL_CALLBACK_RESULT} if {@code value} returns {@code null}; a failure of
     *     {@code close()} is added to it as suppressed
     * @throws ArithmeticException if the JDK cannot build a result of the requested scale
     */
    default BigDecimal sumDecimal(Function<? super T, ? extends BigDecimal> value, int scale) {
        return LazyFolds.sumDecimal(this, value, scale);
    }

    /**
     * Adds the decimal value of every element and rounds the total with the given mode.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. The values are added exactly and the total is rounded once at the
     * end; {@code UNNECESSARY} throws the JDK {@link ArithmeticException} when rounding is
     * needed. An empty view gives zero at the scale. A {@code null} element reaches the
     * callback; a {@code null} value from the callback fails with {@code NULL_CALLBACK_RESULT}
     * and the pass ends. A scale below 0 fails with {@code SCALE_TOO_SMALL} before the source is
     * read. A close failure in the middle of the pass does not stop it: the rest is read first
     * and the failure surfaces at the end.
     *
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @param mode the rounding mode of the final step
     * @return the total at the scale
     * @throws NullPointerException if {@code value} or {@code mode} is {@code null}; nothing is
     *     read
     * @throws DiwanCollectionsScaleTooSmallException with code {@code SCALE_TOO_SMALL} if
     *     {@code scale} is below 0
     * @throws DiwanCollectionsNullCallbackResultException with code
     *     {@code NULL_CALLBACK_RESULT} if {@code value} returns {@code null}; a failure of
     *     {@code close()} is added to it as suppressed
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed
     */
    default BigDecimal sumDecimal(
            Function<? super T, ? extends BigDecimal> value, int scale, RoundingMode mode) {
        return LazyFolds.sumDecimal(this, value, scale, mode);
    }

    /**
     * Averages the double value of every element.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. The count is a {@code long}, so a source past 2^31 elements is
     * averaged correctly. An empty view gives an empty {@link OptionalDouble}. A {@code null}
     * element reaches the callback. A close failure in the middle of the pass does not stop it:
     * the rest is read first and the failure surfaces at the end.
     *
     * @param value the function that gives the double value of one element
     * @return the average, or an empty optional for an empty view
     * @throws NullPointerException if {@code value} is {@code null}; nothing is read
     */
    default OptionalDouble avg(ToDoubleFunction<? super T> value) {
        return LazyFolds.avg(this, value);
    }

    /**
     * Finds the smallest key value of the view, in {@link Comparable} order.
     *
     * <p>The result is the key value, not the element. Read rule: reads the view to the end in
     * one pass and closes the source once; an endless source never returns. A {@code null} key
     * is skipped, so an empty view, or a view where every key is {@code null}, gives an empty
     * {@link Optional}; the first of equal keys is returned. The key function runs once per
     * element. A close failure in the middle of the pass does not stop it: the rest is read
     * first and the failure surfaces at the end.
     *
     * <p>Kotlin: a Kotlin {@code min()} has no parameter, so {@code view.min()} still calls
     * Kotlin's and {@code view.min { ... }} calls this member; no call binds to the wrong one.
     *
     * @param <K> the key type
     * @param key the function that gives the key of one element
     * @return the smallest key, or an empty optional when there is none
     * @throws NullPointerException if {@code key} is {@code null}; nothing is read
     */
    default <K extends Comparable<? super K>> Optional<K> min(
            Function<? super T, ? extends K> key) {
        return LazyFolds.min(this, key);
    }

    /**
     * Finds the largest key value of the view, in {@link Comparable} order.
     *
     * <p>The result is the key value, not the element. Read rule: reads the view to the end in
     * one pass and closes the source once; an endless source never returns. A {@code null} key
     * is skipped, so an empty view, or a view where every key is {@code null}, gives an empty
     * {@link Optional}; the first of equal keys is returned. The key function runs once per
     * element. A close failure in the middle of the pass does not stop it: the rest is read
     * first and the failure surfaces at the end.
     *
     * <p>Kotlin: a Kotlin {@code max()} has no parameter, so {@code view.max()} still calls
     * Kotlin's and {@code view.max { ... }} calls this member; no call binds to the wrong one.
     *
     * @param <K> the key type
     * @param key the function that gives the key of one element
     * @return the largest key, or an empty optional when there is none
     * @throws NullPointerException if {@code key} is {@code null}; nothing is read
     */
    default <K extends Comparable<? super K>> Optional<K> max(
            Function<? super T, ? extends K> key) {
        return LazyFolds.max(this, key);
    }

    /**
     * Folds the elements into one value, starting from an initial value.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. The step receives the running value and the next element, in order;
     * an empty view gives the initial value. A close failure in the middle of the pass does not
     * stop it: the rest is read first and the failure surfaces at the end.
     *
     * <p>Kotlin: this member is Kotlin's {@code fold}. Kotlin's own {@code reduce} takes one
     * parameter and has no initial value, so {@code view.reduce { a, b -> ... }} still calls
     * Kotlin's and {@code view.reduce(initial) { ... }} calls this member; no call binds to the
     * wrong one.
     *
     * @param <R> the result type
     * @param initial the starting value, returned for an empty view
     * @param step the function that combines the running value with one element
     * @return the folded value
     * @throws NullPointerException if {@code step} is {@code null}; nothing is read
     */
    default <R> R reduce(R initial, BiFunction<? super R, ? super T, ? extends R> step) {
        return LazyFolds.reduce(this, initial, step);
    }

    /**
     * Joins the text form of every element with one glue between neighbours.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. Each element is written with {@code String.valueOf}, so a
     * {@code null} element is written as the text {@code null}. An empty view gives an empty
     * string and one element gives its text. A close failure in the middle of the pass does not
     * stop it: the rest is read first and the failure surfaces at the end.
     *
     * @param glue the text written between two elements
     * @return the joined text
     * @throws NullPointerException if {@code glue} is {@code null}; nothing is read
     */
    default String implode(CharSequence glue) {
        return LazyFolds.implode(this, glue);
    }

    /**
     * Joins the text a function gives for every element with one glue between neighbours.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. Each function result is written with {@code String.valueOf}, so a
     * {@code null} result is written as the text {@code null}. An empty view gives an empty
     * string and one element gives its text. A close failure in the middle of the pass does not
     * stop it: the rest is read first and the failure surfaces at the end.
     *
     * @param text the function that gives the text of an element
     * @param glue the text written between two elements
     * @return the joined text
     * @throws NullPointerException if {@code text} or {@code glue} is {@code null}; nothing is
     *     read
     */
    default String implode(Function<? super T, ? extends CharSequence> text, CharSequence glue) {
        return LazyFolds.implode(this, text, glue);
    }

    /**
     * Joins the text form of every element, with a different glue before the last element.
     *
     * <p>Read rule: reads the view to the end in one pass and closes the source once; an endless
     * source never returns. Each element is written with {@code String.valueOf}, so a
     * {@code null} element is written as the text {@code null}. An empty view gives an empty
     * string and one element gives its text. The final glue is used as given, even when it is
     * empty. A close failure in the middle of the pass does not stop it: the rest is read first
     * and the failure surfaces at the end.
     *
     * @param glue the text written between elements, except before the last
     * @param finalGlue the text written before the last element
     * @return the joined text
     * @throws NullPointerException if {@code glue} or {@code finalGlue} is {@code null}; nothing
     *     is read
     */
    default String join(CharSequence glue, CharSequence finalGlue) {
        return LazyFolds.join(this, glue, finalGlue);
    }
}
