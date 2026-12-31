// --- about start ---
// desc: The public list API: factories, lookups and every list operation as default members;
//   the loops live in the List* helpers.
// outline: factories, lookups, sort and set, transform, takeLast, shuffled, applyWhenEmpty,
//   chunkBy, where, whereNull, whereNotNull, whereIn, whereNotIn, whereBetween, whereNotBetween,
//   whereInstanceOf, text, JSON
// --- about end ---
package org.aristonis.diwan.collection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.exception.DiwanCollectionsGroupCountTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsCountTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullFlatMapResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullSortKeyException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPadSizeTooLargeException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsProductTooLargeException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsRangeTooLargeException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsScaleTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeMismatchException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsStepTooSmallException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSumOverflowException;
import org.aristonis.diwan.collection.internal.CollectionJson;
import org.aristonis.diwan.collection.internal.KeyPredicates;
import org.aristonis.diwan.collection.internal.ListAggregates;
import org.aristonis.diwan.collection.internal.ListChunking;
import org.aristonis.diwan.collection.internal.ListCombining;
import org.aristonis.diwan.collection.internal.ListFlow;
import org.aristonis.diwan.collection.internal.ListJoining;
import org.aristonis.diwan.collection.internal.ListKeying;
import org.aristonis.diwan.collection.internal.ListReshaping;
import org.aristonis.diwan.collection.internal.ListSetOperations;
import org.aristonis.diwan.collection.internal.ListSlicing;
import org.aristonis.diwan.collection.internal.ListSorting;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.ListBridge;
import org.aristonis.diwan.collection.list.Partition;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.aristonis.diwan.contracts.support.Jsonable;

/**
 * A read-only {@link List} that is also an {@link Enumerable}.
 *
 * <p>Every method that would change the list throws {@link UnsupportedOperationException}. The
 * {@link #stream()}, {@link #count()} and {@link #isEmpty()} methods are resolved here so that the
 * {@code List} and {@code Enumerable} contracts agree. An implementation normally extends
 * {@link AbstractEnumerableList}, which supplies the read-only behaviour, and provides
 * {@code get(int)} and {@code size()}.
 *
 * <p>The members that return a list return a new read-only list and never change the receiver. On
 * a subtype of EnumerableList the result is a plain EnumerableList and keeps none of the subtype's
 * extra members.
 *
 * @param <T> the element type
 */
public interface EnumerableList<T> extends List<T>, Enumerable<T>, Jsonable {

    /**
     * Tells whether the list has no elements.
     *
     * @return {@code true} when the list has no elements
     */
    @Override
    boolean isEmpty();

    /**
     * Returns the elements as a sequential stream.
     *
     * @return a sequential stream over the elements, in list order
     */
    @Override
    default Stream<T> stream() {
        return List.super.stream();
    }

    /**
     * Counts the elements.
     *
     * @return the number of elements, equal to {@link #size()}
     */
    @Override
    default long count() {
        return size();
    }

    /**
     * Returns a read-only list holding a copy of the given elements; it copies unless the list is
     * already one of the library's own read-only copies.
     *
     * <p>The copy keeps {@code null} elements and the order of the source; later changes to the
     * source do not show in the result.
     *
     * <p>A list returned by {@link #adopt(List)} reads from the list that was handed over and is
     * not a copy, so this method copies it. To read a list you hand over without copying it, call
     * {@link #adopt(List)}.
     *
     * @param elements the elements to copy; it may hold {@code null} elements
     * @param <T> the element type
     * @return a new read-only list with the same elements
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    static <T> EnumerableList<T> of(List<? extends T> elements) {
        if (ListBridge.isCopied(elements)) {
            @SuppressWarnings("unchecked")
            EnumerableList<T> same = (EnumerableList<T>) elements;
            return same;
        }
        return ListBridge.copying(elements);
    }

    /**
     * Returns a read-only list that reads from the given list without copying it.
     *
     * <p>The call hands the list over. The result holds no copy of the elements: {@code get} and
     * {@code size} read the given list each time. Use this method for a list you have just built
     * and will not touch again; use {@link #of(List)} when you keep the list or may change it.
     *
     * <p>After the call, do not change the given list, do not keep a reference that changes it
     * later and do not pass a view of another list, such as the result of {@code subList}. A later
     * change shows through and gives unspecified results; the result does not throw
     * {@link java.util.ConcurrentModificationException}. The result is as thread-safe as the given
     * list: hand it to another thread through a safe publication.
     *
     * <p>The result is {@link java.util.RandomAccess}, so pass an array-backed list such as an
     * {@link java.util.ArrayList}; a {@code LinkedList} works but makes every read slow. To hand
     * over an array, pass {@code Arrays.asList(array)}; the list writes through to the array, so
     * do not change the array afterwards. {@code null} elements are kept.
     *
     * <p>A list this library made as its own read-only copy, or an earlier result of this method,
     * comes back unchanged.
     *
     * @param elements the list to hand over; it may hold {@code null} elements
     * @param <T> the element type
     * @return a read-only list that reads from {@code elements}, or {@code elements} itself when
     *     it is already a read-only list of this library
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    static <T> EnumerableList<T> adopt(List<T> elements) {
        if (ListBridge.isOwn(elements)) {
            return (EnumerableList<T>) elements;
        }
        return ListBridge.adopting(elements);
    }

    /**
     * Wraps one value into a read-only list with one element.
     *
     * <p>A {@code null} value gives an empty list. A {@link List} argument is wrapped as one
     * element: the list is held, not copied or spread, so a caller who wants its elements calls
     * {@link #of(List)}. For a {@code List<X>} argument the result is an
     * {@code EnumerableList<List<X>>}.
     *
     * @param value the value to wrap, may be {@code null}
     * @param <T> the type of the value
     * @return the one-element or empty read-only list
     */
    static <T> EnumerableList<T> wrap(T value) {
        return value == null ? empty() : of(Collections.singletonList(value));
    }

    /**
     * Returns a read-only list with no elements.
     *
     * @param <T> the element type
     * @return an empty read-only list
     */
    static <T> EnumerableList<T> empty() {
        return of(Collections.<T>emptyList());
    }

    /**
     * Returns a read-only list holding the given elements in order.
     *
     * <p>The array is copied, so later changes to it do not show in the result. {@code null}
     * elements are kept. Called with no arguments, the result is empty.
     *
     * @param items the elements; the array may hold {@code null} elements
     * @param <T> the element type
     * @return a new read-only list with the given elements
     * @throws NullPointerException if {@code items} is {@code null}
     */
    @SafeVarargs
    static <T> EnumerableList<T> make(T... items) {
        Objects.requireNonNull(items, "items");
        // Copied element by element: handing the varargs array to another method fails
        // -Xlint:varargs.
        List<T> copy = new ArrayList<>(items.length);
        for (T item : items) {
            copy.add(item);
        }
        return of(copy);
    }

    /**
     * Returns a read-only list of the results of calling a function with {@code 1} up to
     * {@code count}.
     *
     * <p>The function is called in order, once per element, and may return {@code null}. A
     * {@code count} below one gives an empty list and the function is never called.
     *
     * @param count the number of elements to build
     * @param factory the function that builds the element for a one-based position
     * @param <T> the element type
     * @return a new read-only list of {@code factory(1)} up to {@code factory(count)}
     * @throws NullPointerException if {@code factory} is {@code null}, also when {@code count} is
     *     below one
     */
    static <T> EnumerableList<T> times(int count, IntFunction<? extends T> factory) {
        Objects.requireNonNull(factory, "factory");
        if (count < 1) {
            return empty();
        }
        List<T> built = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            built.add(factory.apply(i));
        }
        return of(built);
    }

    /**
     * Returns a read-only list of the integers from one bound to the other, both included.
     *
     * <p>The list counts up when {@code from} is below {@code to} and down when it is above;
     * equal bounds give one value.
     *
     * @param from the first value
     * @param to the last value
     * @return a new read-only list of the values from {@code from} to {@code to}
     * @throws DiwanCollectionsRangeTooLargeException if the range has more
     *     than {@link Integer#MAX_VALUE} values
     */
    static EnumerableList<Integer> range(int from, int to) {
        long size = Math.abs((long) to - from) + 1;
        if (size > Integer.MAX_VALUE) {
            throw new DiwanCollectionsRangeTooLargeException(from, to);
        }
        int step = from <= to ? 1 : -1;
        List<Integer> values = new ArrayList<>((int) size);
        int value = from;
        for (long i = 0; i < size; i++) {
            values.add(value);
            value += step;
        }
        return of(values);
    }

    /**
     * Returns the first element that passes a test, if there is one.
     *
     * <p>The search stops at the first match. When that match is {@code null} the result is empty,
     * because an {@link Optional} cannot hold {@code null}; a later match is not looked for.
     *
     * @param test the test applied to each element
     * @return the first matching element, or an empty optional when none matches or the first
     *     match is {@code null}
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default Optional<T> findFirst(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : this) {
            if (test.test(element)) {
                return Optional.ofNullable(element);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the last element, if there is one.
     *
     * <p>A {@code null} last element also gives an empty result, because an {@link Optional}
     * cannot hold {@code null}.
     *
     * @return the last element, or an empty optional when the list is empty or the last element
     *     is {@code null}
     */
    default Optional<T> findLast() {
        return isEmpty() ? Optional.empty() : Optional.ofNullable(get(size() - 1));
    }

    /**
     * Returns the last element that passes a test, if there is one.
     *
     * <p>The search walks from the end and stops at the first match. When that match is
     * {@code null} the result is empty, because an {@link Optional} cannot hold {@code null}.
     *
     * @param test the test applied to each element
     * @return the last matching element, or an empty optional when none matches or the last match
     *     is {@code null}
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default Optional<T> lastWhere(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        ListIterator<T> backwards = listIterator(size());
        while (backwards.hasPrevious()) {
            T element = backwards.previous();
            if (test.test(element)) {
                return Optional.ofNullable(element);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the first element, failing when the list is empty.
     *
     * @return the first element, which may be {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if the list
     *     is empty
     */
    default T firstOrFail() {
        if (isEmpty()) {
            throw new DiwanCollectionsItemNotFoundException();
        }
        return get(0);
    }

    /**
     * Returns the first element that passes a test, failing when none does.
     *
     * <p>The search stops at the first match, so the test is not called for later elements.
     *
     * @param test the test applied to each element
     * @return the first matching element, which may be {@code null}
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element
     *     matches
     */
    default T firstOrFail(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : this) {
            if (test.test(element)) {
                return element;
            }
        }
        throw new DiwanCollectionsItemNotFoundException();
    }

    /**
     * Returns the only element, failing unless the list has exactly one.
     *
     * <p>The count in the exception is the number found before the search stopped, which for
     * this method is the whole list.
     *
     * @return the only element, which may be {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if the list
     *     is empty
     * @throws DiwanCollectionsMultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND}
     *     if the list has
     *     more than one element
     */
    default T sole() {
        int size = size();
        if (size == 0) {
            throw new DiwanCollectionsItemNotFoundException();
        }
        if (size > 1) {
            throw new DiwanCollectionsMultipleItemsFoundException(size);
        }
        return get(0);
    }

    /**
     * Returns the only element that passes a test, failing unless exactly one does.
     *
     * <p>The whole list is scanned to count the matches. A {@code null} element that passes the
     * test counts as a match.
     *
     * <p>The count in the exception is the number found before the search stopped. This search
     * reads the whole list, so the count is every match.
     *
     * @param test the test applied to each element
     * @return the only matching element, which may be {@code null}
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element
     *     matches
     * @throws DiwanCollectionsMultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND}
     *     if more than
     *     one element matches
     */
    default T sole(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        int matches = 0;
        T first = null;
        for (T element : this) {
            if (test.test(element)) {
                if (matches == 0) {
                    first = element;
                }
                matches++;
            }
        }
        if (matches == 0) {
            throw new DiwanCollectionsItemNotFoundException();
        }
        if (matches > 1) {
            throw new DiwanCollectionsMultipleItemsFoundException(matches);
        }
        return first;
    }

    /**
     * Tells whether at least one element passes a test.
     *
     * <p>The search stops at the first match.
     *
     * @param test the test applied to each element
     * @return {@code true} when an element matches; {@code false} for an empty list
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default boolean containsWhere(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : this) {
            if (test.test(element)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tells whether no element passes a test.
     *
     * @param test the test applied to each element
     * @return {@code true} when no element matches, also for an empty list
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default boolean doesntContainWhere(Predicate<? super T> test) {
        return !containsWhere(test);
    }

    /**
     * Tells whether the list has at least one element.
     *
     * @return {@code true} when the list has an element
     */
    default boolean isNotEmpty() {
        return !isEmpty();
    }

    /**
     * Finds the position of the first element that passes a test.
     *
     * @param test the test applied to each element
     * @return the zero-based index of the first matching element, or {@code -1} when none matches
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default int search(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        int index = 0;
        Iterator<T> iterator = iterator();
        while (iterator.hasNext()) {
            if (test.test(iterator.next())) {
                return index;
            }
            index++;
        }
        return -1;
    }

    /**
     * Returns the elements sorted by a key, smallest key first.
     *
     * <p>The sort is stable, so elements with equal keys keep their order. The key is computed once
     * per element. Use {@link #sortedBy(Function, SortDirection)} for descending order;
     * nulls-first and multi-key orders go through {@link #sortUsing(Comparator)}.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param <K> the key type
     * @param key the function that gives the key of an element
     * @return a new read-only list with the elements in ascending key order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullSortKeyException if {@code key} returns
     *     {@code null} for an element; the context names the index of that element
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default <K extends Comparable<? super K>> EnumerableList<T> sortedBy(
            Function<? super T, ? extends K> key) {
        return ListSorting.sortedBy(this, key, SortDirection.ASC);
    }

    /**
     * Returns the elements sorted by a key in the given direction.
     *
     * <p>The sort is stable, so elements with equal keys keep their order; this holds for
     * {@link SortDirection#DESC} too, which keeps the original order of equal keys. The key is
     * computed once per element. Nulls-first and multi-key orders go through
     * {@link #sortUsing(Comparator)}.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param <K> the key type
     * @param key the function that gives the key of an element
     * @param direction the direction of the sort
     * @return a new read-only list with the elements in key order
     * @throws NullPointerException if {@code key} or {@code direction} is {@code null}
     * @throws DiwanCollectionsNullSortKeyException if {@code key} returns
     *     {@code null} for an element; the context names the index of that element
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default <K extends Comparable<? super K>> EnumerableList<T> sortedBy(
            Function<? super T, ? extends K> key, SortDirection direction) {
        return ListSorting.sortedBy(this, key, direction);
    }

    /**
     * Returns the elements sorted by a comparator.
     *
     * <p>The sort is stable, so elements the comparator treats as equal keep their order. The
     * comparator decides how {@code null} elements sort; a failure it throws propagates as it is.
     * A descending order is {@code Comparator.reverseOrder()}, a multi-key order is
     * {@code Comparator.comparing(...).thenComparing(...)}, and a nulls-first order is
     * {@code Comparator.nullsFirst(...)}.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param order the comparator that gives the order
     * @return a new read-only list with the elements in the comparator's order
     * @throws NullPointerException if {@code order} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> sortUsing(Comparator<? super T> order) {
        return ListSorting.sortUsing(this, order);
    }

    /**
     * Returns the elements without repeats, keeping the first occurrence of each.
     *
     * <p>Two elements are the same when {@code equals} and {@code hashCode} agree, so {@code 1}
     * and {@code 1L} differ and arrays compare by identity. A {@code null} element counts as one
     * value.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * <p>Elements are compared by {@link AbstractEnumerableList#sameness(Object)}.
     *
     * @return a new read-only list in which every element occurs once, in the original order
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> unique() {
        return ListSetOperations.unique(this);
    }

    /**
     * Returns the elements whose key has not been seen before, keeping the first of each key.
     *
     * <p>Keys are compared by {@code equals} and {@code hashCode}, and a {@code null} key counts
     * as one value. The result holds the original elements, not the keys.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * <p>Elements are compared by {@link AbstractEnumerableList#sameness(Object)}.
     *
     * @param key the function that gives the key of an element
     * @return a new read-only list with one original element per distinct key, in the original
     *     order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> unique(Function<? super T, ?> key) {
        return ListSetOperations.unique(this, key);
    }

    /**
     * Returns every occurrence of an element after its first.
     *
     * <p>Two elements are the same when {@code equals} and {@code hashCode} agree, so {@code 1}
     * and {@code 1L} differ and arrays compare by identity. A {@code null} element counts as one
     * value.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * <p>Elements are compared by {@link AbstractEnumerableList#sameness(Object)}.
     *
     * @return a new read-only list of the repeated occurrences, in the original order
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> duplicates() {
        return ListSetOperations.duplicates(this);
    }

    /**
     * Maps each element first, then returns the mapped values of every occurrence after the first.
     *
     * <p>Mapped values are compared by {@code equals} and {@code hashCode}, and a {@code null}
     * value counts as one value. The result holds the mapped values, not the original elements.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param <R> the mapped value type
     * @param value the function that gives the value of an element
     * @return a new read-only list of the mapped values that repeat, in the original order
     * @throws NullPointerException if {@code value} is {@code null}
     */
    default <R> EnumerableList<R> duplicates(Function<? super T, ? extends R> value) {
        return ListSetOperations.duplicates(this, value);
    }

    /**
     * Returns the elements that do not occur in another collection.
     *
     * <p>The list keeps its order and its repeats. The argument is any {@link Iterable}, walked
     * once; a {@code null} in it matches {@code null} elements. Matching uses {@code equals} and
     * {@code hashCode}, not the {@code contains} of this list.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * <p>Elements are compared by {@link AbstractEnumerableList#sameness(Object)}.
     *
     * @param others the elements to leave out
     * @return a new read-only list of the elements missing from {@code others}
     * @throws NullPointerException if {@code others} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> diff(Iterable<?> others) {
        return ListSetOperations.diff(this, others);
    }

    /**
     * Returns the elements that also occur in another collection.
     *
     * <p>The list keeps its order and its repeats. The argument is any {@link Iterable}, walked
     * once; a {@code null} in it matches {@code null} elements. Matching uses {@code equals} and
     * {@code hashCode}, not the {@code contains} of this list.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * <p>Elements are compared by {@link AbstractEnumerableList#sameness(Object)}.
     *
     * @param others the elements to keep
     * @return a new read-only list of the elements present in {@code others}
     * @throws NullPointerException if {@code others} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> intersection(Iterable<?> others) {
        return ListSetOperations.intersection(this, others);
    }

    /**
     * Splits the elements into those that pass a test and those that fail it.
     *
     * <p>The test is called once per element. Each part keeps the original order, and both parts
     * always exist, even when one of them is empty.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the condition that decides which part an element goes to
     * @return the passed and the failed elements as a {@link Partition}
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default Partition<T> partition(Predicate<? super T> test) {
        return ListReshaping.partition(this, test);
    }

    /**
     * Reads one value from every element.
     *
     * <p>The function result is kept for every element in order, so a {@code null} result stays in
     * the list. A {@code null} element is passed to the function like any other.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param <R> the value type
     * @param property the function that reads the value of an element
     * @return a new read-only list of the function results, in the original order
     * @throws NullPointerException if {@code property} is {@code null}
     */
    default <R> EnumerableList<R> pluck(Function<? super T, ? extends R> property) {
        return ListReshaping.pluck(this, property);
    }

    /**
     * Joins the text form of every element with one glue between neighbours.
     *
     * <p>Each element is written with {@code String.valueOf}, so a {@code null} element is written
     * as the text {@code null}. An empty list gives an empty string and one element gives its text.
     *
     * @param glue the text written between two elements
     * @return the joined text
     * @throws NullPointerException if {@code glue} is {@code null}
     */
    default String implode(CharSequence glue) {
        return ListJoining.implode(this, glue);
    }

    /**
     * Joins the text a function gives for every element with one glue between neighbours.
     *
     * <p>Each function result is written with {@code String.valueOf}, so a {@code null} result is
     * written as the text {@code null}. An empty list gives an empty string and one element gives
     * its text.
     *
     * @param text the function that gives the text of an element
     * @param glue the text written between two elements
     * @return the joined text
     * @throws NullPointerException if {@code text} or {@code glue} is {@code null}
     */
    default String implode(Function<? super T, ? extends CharSequence> text, CharSequence glue) {
        return ListJoining.implode(this, text, glue);
    }

    /**
     * Joins the text form of every element, with a different glue before the last element.
     *
     * <p>Each element is written with {@code String.valueOf}, so a {@code null} element is written
     * as the text {@code null}. An empty list gives an empty string and one element gives its text.
     * The final glue is used as given, even when it is empty.
     *
     * @param glue the text written between elements, except before the last
     * @param finalGlue the text written before the last element
     * @return the joined text
     * @throws NullPointerException if {@code glue} or {@code finalGlue} is {@code null}
     */
    default String join(CharSequence glue, CharSequence finalGlue) {
        return ListJoining.join(this, glue, finalGlue);
    }

    /**
     * Writes the elements, in order, as compact JSON text with the built-in strict writer.
     *
     * <p>The writer accepts the value model of {@code StrictJsonEncoder}; text is data and is not
     * made safe to place in HTML. A nested collection is written by its own
     * {@code toJson(JsonEncoder)}. The list is as thread-safe as its source: an adopted source
     * that changes while the text is written may throw {@link ConcurrentModificationException},
     * which reaches the caller unchanged, because only the iterator and for-each are fail-fast.
     *
     * @return the JSON array text
     * @throws DiwanContractsJsonEncodingException if an element is outside the value model of the
     *     writer
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    @Override
    default String toJson() {
        return CollectionJson.compact(Collections.unmodifiableList(this), CollectionJson.BUILT_IN);
    }

    /**
     * Writes the elements, in order, as compact JSON text with the given encoder.
     *
     * <p>The encoder receives a read-only view of the elements, never this list. Override this
     * method to change how this list is written when nested in another value.
     *
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}; the message is
     *     {@code "encoder"} and no element is read first
     * @throws DiwanContractsJsonEncodingException if the encoder rejects a value outside its model
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    @Override
    default String toJson(JsonEncoder encoder) {
        return CollectionJson.compact(Collections.unmodifiableList(this), encoder);
    }

    /**
     * Writes the elements, in order, as indented JSON text with the built-in strict writer.
     *
     * <p>Only this list's own levels are indented; a nested {@code Jsonable}, such as an
     * {@code EnumerableList} or {@code EnumerableMap}, stays compact because it is placed as its
     * own text, while a plain {@code List} or {@code Map} is indented. Text is data and is not made
     * safe to place in HTML.
     *
     * @return the pretty JSON array text
     * @throws DiwanContractsJsonEncodingException if an element is outside the value model of the
     *     writer
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    default String toPrettyJson() {
        return CollectionJson.pretty(Collections.unmodifiableList(this), CollectionJson.BUILT_IN);
    }

    /**
     * Writes the elements, in order, as indented JSON text with the given encoder.
     *
     * <p>The encoder receives a read-only view of the elements, never this list.
     *
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}; the message is
     *     {@code "encoder"} and no element is read first
     * @throws DiwanContractsJsonEncodingException if the encoder rejects a value outside its model
     * @throws ConcurrentModificationException if an adopted source changes while it is read
     */
    default String toPrettyJson(JsonEncoder encoder) {
        return CollectionJson.pretty(Collections.unmodifiableList(this), encoder);
    }

    /**
     * Keeps the elements the test accepts.
     *
     * <p>The elements stay in their original order. A {@code null} element is passed to the test
     * like any other.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test an element must pass to stay
     * @return a new read-only list of the accepted elements, in the original order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> filter(Predicate<? super T> test) {
        return ListReshaping.filter(this, test);
    }

    /**
     * Keeps the elements the test rejects.
     *
     * <p>The elements stay in their original order. A {@code null} element is passed to the test
     * like any other.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test an element must fail to stay
     * @return a new read-only list of the rejected elements, in the original order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> reject(Predicate<? super T> test) {
        return ListReshaping.reject(this, test);
    }

    /**
     * Keeps the elements whose key equals a value.
     *
     * <p>The key of each element is compared with the value by {@link Objects#equals(Object,
     * Object)}, so values of different types never match: an {@link Integer} {@code 5} does not
     * equal a {@link Long} {@code 5L}. A {@code null} value keeps the elements whose key is
     * {@code null}. The elements stay in their original order, and a {@code null} element is
     * passed to the key function like any other.
     *
     * <p>This is {@link #filter(Predicate)} with the test built from the key and the value, so on
     * a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @param value the value the key must equal, or {@code null} to match a {@code null} key
     * @return a new read-only list of the matching elements, in the original order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> where(Function<? super T, ?> key, Object value) {
        return filter(KeyPredicates.<T>equalTo(key, value));
    }

    /**
     * Keeps the elements whose key is {@code null}.
     *
     * <p>Only {@code null} counts: {@code 0}, an empty text, {@code false} and an empty list are
     * not {@code null}. The elements stay in their original order, and a {@code null} element is
     * passed to the key function like any other.
     *
     * <p>This is {@link #filter(Predicate)} with the test built from the key, so on a subclass of
     * {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @return a new read-only list of the elements with a {@code null} key, in the original order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereNull(Function<? super T, ?> key) {
        return filter(KeyPredicates.<T>isNull(key));
    }

    /**
     * Drops the {@code null} elements.
     *
     * <p>Only {@code null} counts: {@code 0}, an empty text, {@code false} and an empty list are
     * kept. The elements stay in their original order.
     *
     * <p>This is {@link #filter(Predicate)}, so on a subclass of
     * {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @return a new read-only list of the elements that are not {@code null}, in the original
     *     order
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereNotNull() {
        return filter(Objects::nonNull);
    }

    /**
     * Keeps the elements whose key is not {@code null}.
     *
     * <p>This is the exact complement of {@link #whereNull(Function)} for the same key function:
     * every element lands in one of the two. {@code 0}, an empty text, {@code false} and an empty
     * list are not {@code null}, so they are kept. A {@code null} element is passed to the key
     * function like any other.
     *
     * <p>This is {@link #reject(Predicate)} with the test of {@link #whereNull(Function)}, so on a
     * subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @return a new read-only list of the elements with a key that is not {@code null}, in the
     *     original order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereNotNull(Function<? super T, ?> key) {
        return reject(KeyPredicates.<T>isNull(key));
    }

    /**
     * Keeps the elements whose key is one of the given values.
     *
     * <p>The key of each element is compared with the values by {@code equals}, so values of
     * different types never match: an {@link Integer} {@code 5} is not in {@code [5L]}. A
     * {@code null} in the values matches an element whose key is {@code null}. The values are
     * copied when this method is called, so a later change to the caller's collection does not
     * change the result; a values element whose {@code hashCode} changes after the call gives an
     * unspecified result. Matching uses only {@code equals} and {@code hashCode}; the rule of the
     * given collection, such as a sorted set's comparator or an identity set, is not used. The
     * elements stay in their original order, and a {@code null} element
     * is passed to the key function like any other.
     *
     * <p>This is {@link #filter(Predicate)} with the test built from the key and the values, so
     * on a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @param values the values the key may equal; may hold {@code null}
     * @return a new read-only list of the matching elements, in the original order
     * @throws NullPointerException if {@code key} or {@code values} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereIn(Function<? super T, ?> key, Collection<?> values) {
        return filter(KeyPredicates.<T>in(key, values));
    }

    /**
     * Keeps the elements whose key is not one of the given values.
     *
     * <p>This is the exact complement of {@link #whereIn(Function, Collection)} for the same key
     * function and values: every element lands in one of the two, so an element whose key is
     * {@code null} is kept unless the values hold {@code null}. The values are compared by
     * {@code equals} and copied when this method is called, so a later change to the caller's
     * collection does not change the result; a values element whose {@code hashCode} changes after
     * the call gives an unspecified result. Matching uses only {@code equals} and
     * {@code hashCode}; the rule of the given collection, such as a sorted set's comparator or an
     * identity set, is not used.
     *
     * <p>This is {@link #reject(Predicate)} with the test of
     * {@link #whereIn(Function, Collection)}, so on a subclass of
     * {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @param values the values the key must not equal; may hold {@code null}
     * @return a new read-only list of the other elements, in the original order
     * @throws NullPointerException if {@code key} or {@code values} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereNotIn(Function<? super T, ?> key, Collection<?> values) {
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
     * {@link String} key compares by {@link String#compareTo(String)}, so {@code "10"} is between
     * {@code "1"} and {@code "5"} and {@code "9"} is not. An exception from {@code compareTo},
     * such as a {@link ClassCastException} from a key of another type than the bounds, reaches
     * the caller unchanged. The {@code compareTo} of the key must be a consistent order, or the
     * result is unspecified. The elements stay in their original order, and a {@code null}
     * element is passed to the key function like any other.
     *
     * <p>This is {@link #filter(Predicate)} with the test built from the key and the bounds, so
     * on a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @param from the lowest key that is kept, included
     * @param to the highest key that is kept, included
     * @param <C> the key type, comparable with itself or a supertype
     * @return a new read-only list of the elements whose key is between, in the original order
     * @throws NullPointerException if {@code key}, {@code from} or {@code to} is {@code null};
     *     the message names the first of them in that order, checked before any element is read
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default <C extends Comparable<? super C>> EnumerableList<T> whereBetween(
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
     * <p>This is {@link #reject(Predicate)} with the test of
     * {@link #whereBetween(Function, Comparable, Comparable)}, so on a subclass of
     * {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param key the function that gives the key of an element
     * @param from the lowest key that is dropped, included
     * @param to the highest key that is dropped, included
     * @param <C> the key type, comparable with itself or a supertype
     * @return a new read-only list of the other elements, in the original order
     * @throws NullPointerException if {@code key}, {@code from} or {@code to} is {@code null};
     *     the message names the first of them in that order, checked before any element is read
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default <C extends Comparable<? super C>> EnumerableList<T> whereNotBetween(
            Function<? super T, ? extends C> key, C from, C to) {
        return reject(KeyPredicates.<T, C>between(key, from, to));
    }

    /**
     * Keeps the elements that are instances of a class, as a list of that class.
     *
     * <p>The result is a plain read-only {@link EnumerableList} of {@code R}, whatever the
     * subclass: {@link AbstractEnumerableList#newList(List)} is not called, because the element
     * type changes. The elements are the same instances, in the original order. A {@code null}
     * element is dropped, and a primitive class such as {@code int.class} matches nothing; use
     * {@code Integer.class}. A subclass or an implementation of the class matches. A
     * {@code Class<?>} variable binds to this form, not to
     * {@link #whereInstanceOf(Class[])}. A bare {@code null} argument matches both overloads and
     * does not compile; cast it to choose one.
     *
     * @param type the class an element must be an instance of
     * @param <R> the result element type
     * @return a new read-only list of the matching elements as {@code R}, in the original order
     * @throws NullPointerException if {@code type} is {@code null}; the message is {@code type}
     */
    default <R> EnumerableList<R> whereInstanceOf(Class<R> type) {
        return ListReshaping.ofType(this, type);
    }

    /**
     * Keeps the elements that are instances of any of the given classes.
     *
     * <p>The elements are the same instances, in the original order, with no duplicates for
     * overlapping classes. The result keeps the element type {@code T} and, on a subclass of
     * {@link AbstractEnumerableList}, is built by {@link AbstractEnumerableList#newList(List)}
     * like {@link #filter(Predicate)}. A call with no classes gives an empty result. A
     * {@code null} element is dropped, and a primitive class such as {@code int.class} matches
     * nothing. The array is copied when this is called.
     *
     * @param types the classes an element may be an instance of
     * @return a new read-only list of the matching elements, in the original order
     * @throws NullPointerException if {@code types} or one of its elements is {@code null}; the
     *     message is {@code types}, and the check runs before any element is read
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> whereInstanceOf(Class<?>... types) {
        return filter(KeyPredicates.<T>instanceOfAny(types));
    }

    /**
     * Turns every element into one value.
     *
     * <p>This is the same operation as {@link #pluck(Function)} under the other name. The function
     * result is kept for every element in order, so a {@code null} result stays in the list.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param <R> the value type
     * @param mapper the function that gives the value of an element
     * @return a new read-only list of the function results, in the original order
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <R> EnumerableList<R> map(Function<? super T, ? extends R> mapper) {
        return ListReshaping.map(this, mapper);
    }

    /**
     * Turns every element into an iterable and joins the results into one list.
     *
     * <p>Each returned iterable is read once, and its elements are appended in order. A
     * {@code null} element inside a returned iterable is kept. A {@code null} result throws
     * {@code NullPointerException} with a message that names the index of the element.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param <R> the value type
     * @param mapper the function that gives the iterable of an element
     * @return a new read-only list of all the returned elements, in order
     * @throws NullPointerException if {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullFlatMapResultException if {@code mapper}
     *     returns {@code null} for an element
     */
    default <R> EnumerableList<R> flatMap(
            Function<? super T, ? extends Iterable<? extends R>> mapper) {
        return ListReshaping.flatMap(this, mapper);
    }

    /**
     * Runs an action on every element, once and in order.
     *
     * <p>The list itself is returned, not a copy. An exception thrown by the action propagates to
     * the caller. To stop early, use {@link #eachWhile(Predicate)}; this member cannot stop early.
     *
     * @param action the action run on each element
     * @return this list itself
     * @throws NullPointerException if {@code action} is {@code null}
     */
    default EnumerableList<T> each(Consumer<? super T> action) {
        return ListFlow.each(this, action);
    }

    /**
     * Runs a test on the elements in order while it returns {@code true}.
     *
     * <p>The walk stops after the first element the test rejects. The list itself is returned, not
     * a copy. {@link #each(Consumer)} cannot stop early.
     *
     * @param test the test run on each element; {@code false} ends the walk
     * @return this list itself
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default EnumerableList<T> eachWhile(Predicate<? super T> test) {
        return ListFlow.eachWhile(this, test);
    }

    /**
     * Hands this list to an action and returns this list.
     *
     * <p>The action receives the list itself, not a copy. Side effects in the middle of a chain
     * belong here.
     *
     * @param action the action run on this list
     * @return this list itself
     * @throws NullPointerException if {@code action} is {@code null}
     */
    default EnumerableList<T> tap(Consumer<? super EnumerableList<T>> action) {
        return ListFlow.tap(this, action);
    }

    /**
     * Hands this list to a function and returns what the function returns.
     *
     * <p>The function receives the list itself. Its result is returned as is, including
     * {@code null}.
     *
     * @param <R> the result type
     * @param callback the function applied to this list
     * @return the function result, unchanged
     * @throws NullPointerException if {@code callback} is {@code null}
     */
    default <R> R pipe(Function<? super EnumerableList<T>, ? extends R> callback) {
        return ListFlow.pipe(this, callback);
    }

    /**
     * Applies a callback to this list when the condition is {@code true}, otherwise returns this
     * list.
     *
     * <p>When the condition is {@code true} the result is the callback applied to this list, as
     * returned. When it is {@code false} the result is this list itself. The callback is checked
     * for {@code null} before the condition is read, even when it would not run. A callback that
     * returns {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * <p>The name is {@code applyWhen} rather than {@code when} because {@code when} is a keyword
     * in Kotlin.
     *
     * @param condition the flag choosing the branch
     * @param callback the transformation run when the condition is {@code true}
     * @return the callback result, or this list itself
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code callback}
     *     returns {@code null}
     */
    default EnumerableList<T> applyWhen(
            boolean condition, UnaryOperator<EnumerableList<T>> callback) {
        return ListFlow.applyWhen(this, condition, callback);
    }

    /**
     * Applies a callback to this list when the condition is {@code true}, otherwise applies a
     * second callback.
     *
     * <p>The result is the callback applied to this list when the condition is {@code true}, and
     * {@code otherwise} applied to this list when it is {@code false}. Both are checked for
     * {@code null} before the condition is read, even when that branch does not run. A callback
     * that returns {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * @param condition the flag choosing the branch
     * @param callback the transformation run when the condition is {@code true}
     * @param otherwise the transformation run when the condition is {@code false}
     * @return the result of the chosen transformation
     * @throws NullPointerException if {@code callback} or {@code otherwise} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     transformation returns {@code null}
     */
    default EnumerableList<T> applyWhen(
            boolean condition, UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return ListFlow.applyWhen(this, condition, callback, otherwise);
    }

    /**
     * Applies a callback to this list when it is empty, otherwise returns this list.
     *
     * <p>When the list is empty the result is the callback applied to this list, as returned.
     * When it is not empty the result is this list itself and the callback does not run. The
     * callback is checked for {@code null} before the list is read, even when it would not run.
     * A callback that returns {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * @param callback the transformation run when the list is empty
     * @return the callback result, or this list itself
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code callback}
     *     returns {@code null}
     */
    default EnumerableList<T> applyWhenEmpty(UnaryOperator<EnumerableList<T>> callback) {
        return ListFlow.applyWhenEmpty(this, callback);
    }

    /**
     * Applies a callback to this list when it is empty, otherwise applies a second callback.
     *
     * <p>The result is the callback applied to this list when the list is empty, and
     * {@code otherwise} applied to this list when it is not. Both are checked for {@code null}
     * before the list is read, even when that branch does not run. A callback that returns
     * {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * @param callback the transformation run when the list is empty
     * @param otherwise the transformation run when the list is not empty
     * @return the result of the chosen transformation
     * @throws NullPointerException if {@code callback} or {@code otherwise} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     transformation returns {@code null}
     */
    default EnumerableList<T> applyWhenEmpty(
            UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return ListFlow.applyWhenEmpty(this, callback, otherwise);
    }

    /**
     * Applies a callback to this list when the condition is {@code false}, otherwise returns this
     * list.
     *
     * <p>When the condition is {@code false} the result is the callback applied to this list, as
     * returned. When it is {@code true} the result is this list itself. The callback is checked
     * for {@code null} before the condition is read, even when it would not run. A callback that
     * returns {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * @param condition the flag choosing the branch
     * @param callback the transformation run when the condition is {@code false}
     * @return the callback result, or this list itself
     * @throws NullPointerException if {@code callback} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code callback}
     *     returns {@code null}
     */
    default EnumerableList<T> applyUnless(
            boolean condition, UnaryOperator<EnumerableList<T>> callback) {
        return ListFlow.applyUnless(this, condition, callback);
    }

    /**
     * Applies a callback to this list when the condition is {@code false}, otherwise applies a
     * second callback.
     *
     * <p>The result is the callback applied to this list when the condition is {@code false}, and
     * {@code otherwise} applied to this list when it is {@code true}. Both are checked for
     * {@code null} before the condition is read, even when that branch does not run. A callback
     * that returns {@code null} is rejected; side effects belong in {@link #tap}.
     *
     * @param condition the flag choosing the branch
     * @param callback the transformation run when the condition is {@code false}
     * @param otherwise the transformation run when the condition is {@code true}
     * @return the result of the chosen transformation
     * @throws NullPointerException if {@code callback} or {@code otherwise} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the chosen
     *     transformation returns {@code null}
     */
    default EnumerableList<T> applyUnless(
            boolean condition, UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return ListFlow.applyUnless(this, condition, callback, otherwise);
    }

    /**
     * Returns a new list holding the elements of this list followed by the elements of an iterable.
     *
     * <p>This list comes first, then the items in their iteration order. Null elements are kept.
     * The iterable is read once, and an empty iterable or an empty list is fine. Concatenating a
     * list with itself doubles it.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param items the elements to append, read once
     * @return a new list with the elements of this list and then the items
     * @throws NullPointerException if {@code items} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> concat(Iterable<? extends T> items) {
        return ListCombining.concat(this, items);
    }

    /**
     * Returns a new list with the elements in opposite order.
     *
     * <p>The result is a copy and this list is left unchanged. Null elements are kept, and an empty
     * list gives an empty list. This is not the JDK 21 {@code reversed} view of a list.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @return a new list with the elements, last to first
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> reverse() {
        return ListReshaping.reverse(this);
    }

    /**
     * Returns a new list with the elements in random order, drawn from the given generator.
     *
     * <p>The result is a copy and this list is left unchanged. The given {@link Random} is the
     * one used, so it advances, and the same seed on the same list gives the same order on the
     * same Java runtime. Null elements are kept, and an empty list gives an empty list.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param random the generator that picks the order
     * @return a new read-only list with the same elements in random order
     * @throws NullPointerException if {@code random} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> shuffled(Random random) {
        return ListReshaping.shuffled(this, random);
    }

    /**
     * Returns a new list with the elements in random order.
     *
     * <p>The result is a copy and this list is left unchanged. The order comes from a new
     * {@link Random} on each call, so the order is not for security use. For that, pass a
     * {@link java.security.SecureRandom} to {@link #shuffled(Random)}. Null elements are kept, and
     * an empty list gives an empty list.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @return a new read-only list with the same elements in random order
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> shuffled() {
        return ListReshaping.shuffled(this, new Random());
    }

    /**
     * Combines this list with another iterable pair by pair through a function, up to the end of
     * the shorter side.
     *
     * <p>The shorter side decides the length of the result; the extra elements of the longer side
     * are left out. A {@code null} element is passed to the combiner as it is. An empty side gives
     * an empty list. To keep the extra elements, use {@link #zipAll(Iterable, BiFunction)}.
     *
     * <p>The other iterable is read once and only as far as needed, so an endless one is fine. The
     * pass of a lazy view given as {@code other} ends with this call, which closes its source
     * unless the view is {@link LazyEnumerable#keepOpen() kept open}.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass. A Kotlin call
     * {@code list.zip(other) { a, b -> }} binds to this member, which stops at the shorter side
     * like Kotlin's own {@code zip}.
     *
     * @param other the iterable that gives the right side of each pair, read once
     * @param combiner the function that builds one result from a left and a right element
     * @param <U> the element type of the other iterable
     * @param <R> the element type of the result
     * @return a new list with one combined element per pair, as long as the shorter side
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    default <U, R> EnumerableList<R> zip(
            Iterable<? extends U> other, BiFunction<? super T, ? super U, ? extends R> combiner) {
        return ListCombining.zip(this, other, combiner);
    }

    /**
     * Combines this list with another iterable pair by pair through a function, up to the end of
     * the longer side.
     *
     * <p>The longer side decides the length of the result. The combiner receives {@code null}
     * for the side that has run out, and a {@code null} element is passed as it is, so the two
     * look the same to the combiner. Two empty sides give an empty list, and both iterables are
     * read once. To stop at the shorter side, use {@link #zip(Iterable, BiFunction)}.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param other the iterable that gives the right side of each pair, read once to its end
     * @param combiner the function that builds one result from a left and a right element; it gets
     *     {@code null} for the side that is shorter
     * @param <U> the element type of the other iterable
     * @param <R> the element type of the result
     * @return a new list with one combined element per pair, as long as the longer side
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    default <U, R> EnumerableList<R> zipAll(
            Iterable<? extends U> other, BiFunction<? super T, ? super U, ? extends R> combiner) {
        return ListCombining.zipAll(this, other, combiner);
    }

    /**
     * Returns a new map that pairs each item of this list, as the key, with the value at the same
     * position in another list.
     *
     * <p>Only the position counts. The sizes must be equal: a size mismatch throws before any entry
     * is built, with code {@code SIZE_MISMATCH}. A later
     * duplicate key keeps its first position and takes the later value. A {@code null} key and a
     * {@code null} value are ordinary entries. This list and the values are read once, at call
     * time, so a later change to either does not change the result. This list is never changed.
     *
     * <p>The result is a new read-only {@link EnumerableMap}.
     *
     * @param values the list that gives the value at each position, read once
     * @param <V> the value type of the result
     * @return a new map from each item to the value at its position
     * @throws NullPointerException if {@code values} is {@code null}
     * @throws DiwanCollectionsSizeMismatchException if {@code values} has a different size
     */
    default <V> EnumerableMap<T, V> combine(List<? extends V> values) {
        return ListKeying.combine(this, values);
    }

    /**
     * Returns every combination of one item from this list and one item from each given list.
     *
     * <p>Each combination is one row. This list varies slowest, the first given list next and
     * the last given list fastest, so {@code [1, 2]} with {@code [a, b]} gives {@code [1, a]},
     * {@code [1, b]}, {@code [2, a]}, {@code [2, b]}. With no lists, each item makes a row of
     * one item. If this list or any given list is empty, the result is empty; that is decided
     * before the size check.
     *
     * <p>The number of rows must not be above {@code Integer.MAX_VALUE - 8}. The sizes are
     * checked before any item is read; a larger result throws
     * {@link DiwanCollectionsProductTooLargeException} with code {@code PRODUCT_TOO_LARGE},
     * and its message and context hold the sizes only. Each given list is read once, at call
     * time, so a later change to it does not change the result. This list is never changed.
     * The result is built in memory, one list per row, and the row count is the product of the
     * sizes, so a few lists of a few thousand items already need gigabytes; the ceiling is the
     * largest list Java can hold, not a memory budget.
     *
     * <p>The result and every row are new read-only lists.
     *
     * @param lists the lists that give the other items of each row, each read once
     * @return a new list of rows, empty if any input is empty
     * @throws NullPointerException if {@code lists} or one of its elements is {@code null}
     * @throws DiwanCollectionsProductTooLargeException if the number of rows is too large
     */
    default EnumerableList<EnumerableList<T>> crossJoin(List<? extends List<? extends T>> lists) {
        return ListCombining.crossJoin(this, lists);
    }

    /**
     * Returns a new list grown to at least the given number of elements with a value.
     *
     * <p>A positive size pads at the end and a negative size pads at the start. When the size,
     * taken without its sign, is not larger than the element count, including a size of zero, the
     * result is a plain copy. The value may be {@code null}.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param size the target element count; its sign picks the side that is padded
     * @param value the value added, which may be {@code null}
     * @return a new list padded to the target size, or a copy of this list
     * @throws DiwanCollectionsPadSizeTooLargeException if the size is too
     *     large for a list, including {@link Integer#MIN_VALUE} and {@link Integer#MAX_VALUE}
     */
    default EnumerableList<T> pad(int size, T value) {
        return ListReshaping.pad(this, size, value);
    }

    /**
     * Returns a new list with the elements from an offset to the end.
     *
     * <p>An offset of zero or more counts from the start and is clamped to the size. An offset
     * below zero counts from the end and is clamped to zero. An offset past the end gives an
     * empty list. For example, {@code slice(-2)} of {@code [a, b, c, d]} is {@code [c, d]}.
     * Take care with a computed negative offset: it reads from the end, not as an error. The
     * scan reads the list from the start.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param offset the start position; below zero it counts from the end
     * @return a new read-only list of the elements from the offset on
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> slice(int offset) {
        return ListSlicing.slice(this, offset);
    }

    /**
     * Returns a new list with a run of elements from an offset.
     *
     * <p>An offset of zero or more counts from the start and is clamped to the size. An offset
     * below zero counts from the end and is clamped to zero. A length of zero or more gives at
     * most that many elements. A length below zero stops that many elements before the end. A
     * length of zero, or an offset past the end, gives an empty list. For example,
     * {@code slice(1, 2)} of {@code [a, b, c, d]} is {@code [b, c]}. Take care with a computed
     * negative offset or length: it reads from the end, not as an error. The scan reads the list
     * from the start.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param offset the start position; below zero it counts from the end
     * @param length the most elements to take; below zero it stops that many before the end
     * @return a new read-only list of the selected elements
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> slice(int offset, int length) {
        return ListSlicing.slice(this, offset, length);
    }

    /**
     * Returns a new list with the first elements, up to a count.
     *
     * <p>The result is shorter than the count when the list is. A count of zero gives an empty
     * list, and a count below zero throws. For example, {@code take(2)} of {@code [1, 2, 3]} is
     * {@code [1, 2]}. For the elements at the end, use {@link #takeLast(int)}.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param count the most elements to take, at least zero
     * @return a new read-only list of the first elements
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> take(int count) {
        return ListSlicing.take(this, count);
    }

    /**
     * Returns a new list with the last elements, up to a count, in list order.
     *
     * <p>The result is shorter than the count when the list is. A count of zero gives an empty
     * list, and a count below zero throws. For example, {@code takeLast(2)} of {@code [1, 2, 3]}
     * is {@code [2, 3]}.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param count the most elements to take, at least zero
     * @return a new read-only list of the last elements
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> takeLast(int count) {
        return ListSlicing.takeLast(this, count);
    }

    /**
     * Returns a new list without the first elements, up to a count.
     *
     * <p>A count of at least the size gives an empty list. A count of zero returns every element,
     * and a count below zero throws. For example, {@code skip(2)} of {@code [1, 2, 3]} is
     * {@code [3]}.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param count the number of leading elements to leave out, at least zero
     * @return a new read-only list of the elements after the skipped ones
     * @throws DiwanCollectionsCountTooSmallException if {@code count} is below zero
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> skip(int count) {
        return ListSlicing.skip(this, count);
    }

    /**
     * Returns a new list with every step-th element, from the start.
     *
     * <p>It keeps the positions 0, step, 2 * step and so on. For example, {@code nth(4)} of
     * {@code [a, b, c, d, e, f]} is {@code [a, e]}. A step below one throws.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param step the distance between kept positions, at least one
     * @return a new read-only list of every step-th element
     * @throws DiwanCollectionsStepTooSmallException if the step is below
     *     one, or with {@link DiwanCollectionsNullCallbackResultException} if a {@code newList}
     *     override returns
     *     {@code null}
     */
    default EnumerableList<T> nth(int step) {
        return ListSlicing.nth(this, step);
    }

    /**
     * Returns a new list with every step-th element, from an offset.
     *
     * <p>It keeps the positions offset, offset + step, offset + 2 * step and so on. A negative
     * offset counts from the end, as in {@code slice}. The offset never throws: one past the
     * end gives an empty list. For example, {@code nth(4, 1)} of {@code [a, b, c, d, e, f]} is
     * {@code [b, f]}. A step below one throws.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param step the distance between kept positions, at least one
     * @param offset the position of the first kept element; below zero it counts from the end
     * @return a new read-only list of every step-th element from the offset
     * @throws DiwanCollectionsStepTooSmallException if the step is below
     *     one, or with {@link DiwanCollectionsNullCallbackResultException} if a {@code newList}
     *     override returns
     *     {@code null}
     */
    default EnumerableList<T> nth(int step, int offset) {
        return ListSlicing.nth(this, step, offset);
    }

    /**
     * Returns a new list with one page of elements.
     *
     * <p>Pages start at 1, and a page of 0 or less is the first page, so {@code forPage(0, n)}
     * equals {@code forPage(1, n)}. The last page may be shorter, and a page past the end is
     * empty. For example, {@code forPage(2, 2)} of {@code [one, two, three, four]} is
     * {@code [three, four]}. A page size below one throws.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param page the page number, starting at 1; a page of 0 or less is the first page
     * @param perPage the number of elements on a full page, at least one
     * @return a new read-only list of the elements of the page
     * @throws DiwanCollectionsSizeTooSmallException if {@code perPage} is
     *     below one, or with {@link DiwanCollectionsNullCallbackResultException} if a
     *     {@code newList} override returns
     *     {@code null}
     */
    default EnumerableList<T> forPage(int page, int perPage) {
        return ListSlicing.forPage(this, page, perPage);
    }

    /**
     * Keeps the elements before the first one the test accepts.
     *
     * <p>The test is called once per element, in order, and not after the element it accepts.
     * For example, {@code [1, 2, 3, 4].takeUntil(x -> x == 3)} is {@code [1, 2]}. A
     * {@code null} element is passed to the test like any other.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test that ends the run, called once per element until it accepts one
     * @return a new read-only list of the elements before the first accepted one
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> takeUntil(Predicate<? super T> test) {
        return ListSlicing.takeUntil(this, test);
    }

    /**
     * Keeps the leading run of elements the test accepts.
     *
     * <p>The test is called once per element, in order, and not after the first element it
     * rejects. For example, {@code [1, 1, 2, 2, 3].takeWhile(x -> x == 1)} is {@code [1, 1]}.
     * A {@code null} element is passed to the test like any other.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test each leading element must pass to stay
     * @return a new read-only list of the leading elements that pass
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> takeWhile(Predicate<? super T> test) {
        return ListSlicing.takeWhile(this, test);
    }

    /**
     * Drops the elements before the first one the test accepts.
     *
     * <p>The test is called once per element, in order, until it accepts one; after that it is
     * not called again. For example, {@code [1, 1, 2, 2, 3, 3, 4, 4].skipUntil(x -> x == 3)} is
     * {@code [3, 3, 4, 4]}. When nothing matches, the result is an empty list.
     * A {@code null} element is passed to the test like any other.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test that finds the first element to keep
     * @return a new read-only list of the first accepted element and the rest
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> skipUntil(Predicate<? super T> test) {
        return ListSlicing.skipUntil(this, test);
    }

    /**
     * Drops the leading run of elements the test accepts.
     *
     * <p>The test is called once per element, in order, and not after the first element it
     * rejects. For example, {@code [1, 1, 2, 2, 3, 3, 4, 4].skipWhile(x -> x == 1)} is
     * {@code [2, 2, 3, 3, 4, 4]}. A test that accepts every element gives an empty list.
     * A {@code null} element is passed to the test like any other.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param test the test each leading element must pass to be dropped
     * @return a new read-only list of the first rejected element and the rest
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> skipWhile(Predicate<? super T> test) {
        return ListSlicing.skipWhile(this, test);
    }

    /**
     * Splits the list into lists of a given size, the last one smaller when needed.
     *
     * <p>For example, {@code range(1, 10).chunk(3)} is
     * {@code [[1, 2, 3], [4, 5, 6], [7, 8, 9], [10]]}. An empty list gives an empty list.
     * The list is read once into a snapshot, and each element is then copied into its inner list.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param size the elements in each inner list; at least 1
     * @return a new read-only list of read-only lists of at most {@code size} elements
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsNullCallbackResultException} if a {@code
     *     newList} override
     *     returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> chunk(int size) {
        return ListChunking.chunk(this, size);
    }

    /**
     * Groups the list into runs, closing a run when the test rejects the next element.
     *
     * <p>The test receives the next element and an unmodifiable view of the chunk collected
     * so far. {@code true} keeps the element in the chunk; {@code false} closes the chunk and
     * starts a new one with the element. The first element only starts a chunk, so the test is
     * not called for it. For example, with a test that compares the element to the last one in
     * the chunk, {@code [A, A, B, B, C, C, C]} is {@code [[A, A], [B, B], [C, C, C]]}. An empty
     * list gives an empty list. The view is not a copy and changes as the chunk grows.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param test the test given the next element and the chunk so far
     * @return a new read-only list of read-only lists, one per run
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> chunkWhile(
            BiPredicate<? super T, ? super List<T>> test) {
        return ListChunking.chunkWhile(this, test);
    }

    /**
     * Groups the list into runs of adjacent elements whose keys are equal.
     *
     * <p>The key function is called exactly once per element, in list order. Each key is
     * compared with the key of the element before it using {@link Objects#equals(Object, Object)}.
     * So {@code null} keys are equal to each other, {@code NaN} equals {@code NaN}, {@code 0.0}
     * and {@code -0.0} are different, and {@code BigDecimal} values {@code 1.0} and {@code 1.00}
     * are different. Arrays compare by identity, so two arrays with equal contents are different
     * keys; for a composite key, use a List, for example {@code Arrays.asList(a, b)}, and avoid
     * {@code List.of} when a part can be {@code null}. Equal keys that are not next to each other
     * start a new run. For example,
     * with the identity function, {@code [1, 1, 2, 2, 3, 3, 3]} is
     * {@code [[1, 1], [2, 2], [3, 3, 3]]}. An empty list gives an empty list.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param key the function that gives the key of an element; it may return {@code null}
     * @return a new read-only list of read-only lists, one per run
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> chunkBy(Function<? super T, ?> key) {
        return ListChunking.chunkBy(this, key);
    }

    /**
     * Splits the list into at most a given number of lists, the larger ones first.
     *
     * <p>The result holds at most {@code groups} lists, and the first {@code count % groups}
     * lists are one element longer than the rest. No list is empty, so a list with fewer
     * elements than {@code groups} gives one list per element. For example, 10 elements split
     * into 3 give lists of 4, 3 and 3 elements, and split into 6 give lists of 2, 2, 2, 2, 1
     * and 1 elements. An empty list gives an empty list.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param groups the most lists to build; at least 1
     * @return a new read-only list of read-only lists, in source order
     * @throws DiwanCollectionsGroupCountTooSmallException if
     *     {@code groups} is below 1, or with {@link DiwanCollectionsNullCallbackResultException}
     *     if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> split(int groups) {
        return ListChunking.split(this, groups);
    }

    /**
     * Splits the list into chunks of equal size, giving at most a given number of lists.
     *
     * <p>Each list holds {@code ceil(count / groups)} elements and the lists are filled from
     * the front, so the result holds at most {@code groups} lists and can hold fewer. For
     * example, 10 elements split into 3 give lists of 4, 4 and 2 elements, and split into 6
     * give five lists of 2 elements. An empty list gives an empty list.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param groups the most lists to build; at least 1
     * @return a new read-only list of read-only lists, in source order
     * @throws DiwanCollectionsGroupCountTooSmallException if
     *     {@code groups} is below 1, or with {@link DiwanCollectionsNullCallbackResultException}
     *     if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> splitIn(int groups) {
        return ListChunking.splitIn(this, groups);
    }

    /**
     * Cuts the list into overlapping windows of a given size, moving one element each time.
     *
     * <p>{@code sliding(size)} is {@code sliding(size, 1)}. Each window holds {@code size}
     * elements, so the result holds {@code count - size + 1} windows, and none when the list
     * is shorter than {@code size}. For example, {@code range(1, 3).sliding(2)} is
     * {@code [[1, 2], [2, 3]]}. Windows overlap and are separate lists. Each window is a
     * copy, so memory is about the number of windows times {@code size}.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param size the elements in each window; at least 1
     * @return a new read-only list of read-only lists, in source order
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsNullCallbackResultException} if a {@code
     *     newList} override
     *     returns {@code null}
     */
    default EnumerableList<EnumerableList<T>> sliding(int size) {
        return ListChunking.sliding(this, size);
    }

    /**
     * Cuts the list into overlapping windows of a given size, starting every step elements.
     *
     * <p>Only full windows of {@code size} elements are kept, starting at positions 0,
     * {@code step}, {@code 2 * step} and so on. The result holds
     * {@code (count - size) / step + 1} windows, and none when the list is shorter than
     * {@code size}. For example, {@code range(1, 5).sliding(2, 3)} is
     * {@code [[1, 2], [4, 5]]}. Windows may overlap and are separate lists. {@code size} is
     * checked before {@code step}. Each window is a copy, so memory is about the number of
     * windows times {@code size}.
     *
     * <p>The result is a new read-only list, never the receiver, and null elements are kept.
     * On a subclass of {@link AbstractEnumerableList} each inner list is built by
     * {@link AbstractEnumerableList#newList(List)}; the outer list is a plain list.
     *
     * @param size the elements in each window; at least 1
     * @param step the distance between the starts of two windows; at least 1
     * @return a new read-only list of read-only lists, in source order
     * @throws DiwanCollectionsSizeTooSmallException if {@code size} is
     *     below 1, or with {@link DiwanCollectionsStepTooSmallException} if {@code step} is below
     *     1, or with
     *     {@link DiwanCollectionsNullCallbackResultException} if a {@code newList} override
     *     returns
     *     {@code null}
     */
    default EnumerableList<EnumerableList<T>> sliding(int size, int step) {
        return ListChunking.sliding(this, size, step);
    }

    /**
     * Adds the long value of every element, in list order.
     *
     * <p>The arithmetic is exact: a running total may pass the long range and come back, and
     * only the exact total is checked. For example, with values {@code Long.MAX_VALUE}, 1 and
     * -1 the sum is {@code Long.MAX_VALUE}. Every element is read before the total is checked.
     * An empty list gives 0. Null elements reach the callback. For a double-valued number use
     * {@code sumDouble} and for money use {@code sumDecimal}.
     *
     * @param value the function that gives the long value of one element
     * @return the exact total, or 0 for an empty list
     * @throws NullPointerException if {@code value} is null
     * @throws DiwanCollectionsSumOverflowException if the exact total is
     *     outside the long range, after every element was read
     */
    default long sum(ToLongFunction<? super T> value) {
        return ListAggregates.sum(this, value);
    }

    /**
     * Adds the double value of every element, in list order, with plain IEEE addition.
     *
     * <p>The total starts at 0.0 and no compensation is applied, so the result depends on the
     * order of the elements. For example, the values 0.1 and 0.2 give 0.30000000000000004.
     * Infinity and NaN are results, not errors: a sum that overflows gives infinity, and a NaN
     * element gives NaN. A long above 2^53 loses its last digits when it is read as a double.
     * An empty list gives 0.0. Null elements reach the callback. For money use
     * {@code sumDecimal}, and for an exact long total use {@code sum}.
     *
     * @param value the function that gives the double value of one element
     * @return the IEEE total, or 0.0 for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    default double sumDouble(ToDoubleFunction<? super T> value) {
        return ListAggregates.sumDouble(this, value);
    }

    /**
     * Adds the decimal value of every element and rounds the total half up.
     *
     * <p>The values are added exactly, and the total is rounded once at the end, so
     * {@code [0.125, 0.125]} at scale 2 gives 0.25. The rounding mode is HALF_UP.
     * An empty list gives zero at the scale.
     * Null elements reach the callback. A null value from the callback throws
     * {@code NULL_CALLBACK_RESULT} and the walk stops. A scale below 0 throws
     * {@code SCALE_TOO_SMALL} before the list is read; scale 0 is accepted. The scale is the
     * caller's size request and is not capped: a huge scale may take long or exhaust memory,
     * and {@code Integer.MAX_VALUE} throws the JDK {@code ArithmeticException}.
     *
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @return the total at the scale, or zero at the scale for an empty list
     * @throws NullPointerException if {@code value} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below
     *     0, or with {@link DiwanCollectionsNullCallbackResultException} if {@code value} returns
     *     null
     * @throws ArithmeticException if the JDK cannot build a result of the requested scale
     */
    default BigDecimal sumDecimal(Function<? super T, ? extends BigDecimal> value, int scale) {
        return ListAggregates.sumDecimal(this, value, scale, RoundingMode.HALF_UP);
    }

    /**
     * Adds the decimal value of every element and rounds the total with the given mode.
     *
     * <p>The values are added exactly, and the total is rounded once at the end, so
     * {@code [0.125, 0.125]} at scale 2 gives 0.25. {@code UNNECESSARY} throws the JDK
     * {@code ArithmeticException} when rounding is needed.
     * An empty list gives zero at the scale.
     * Null elements reach the callback. A null value from the callback throws
     * {@code NULL_CALLBACK_RESULT} and the walk stops. A scale below 0 throws
     * {@code SCALE_TOO_SMALL} before the list is read; scale 0 is accepted. The scale is the
     * caller's size request and is not capped: a huge scale may take long or exhaust memory,
     * and {@code Integer.MAX_VALUE} throws the JDK {@code ArithmeticException}.
     *
     * @param value the function that gives the decimal value of one element
     * @param scale the number of fraction digits of the result
     * @param mode the rounding mode of the final step
     * @return the total at the scale, or zero at the scale for an empty list
     * @throws NullPointerException if {@code value} or {@code mode} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below
     *     0, or with {@link DiwanCollectionsNullCallbackResultException} if {@code value} returns
     *     null
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed,
     *     or if the JDK cannot build a result of the requested scale
     */
    default BigDecimal sumDecimal(
            Function<? super T, ? extends BigDecimal> value, int scale, RoundingMode mode) {
        return ListAggregates.sumDecimal(this, value, scale, mode);
    }

    /**
     * Averages the double value of every element, in list order.
     *
     * <p>The mean is the plain double sum divided by the element count, so the result is always
     * a double. For example, the values 4 and 2 give 3.0. The sum uses plain IEEE addition, so
     * a long above 2^53 loses its last digits when it is read as a double, and a huge sum can
     * reach infinity. An empty list gives an empty {@link OptionalDouble}. Null
     * elements reach the callback, and a null {@code Integer} unboxed in the callback throws
     * {@link NullPointerException}.
     *
     * @param value the function that gives the double value of one element
     * @return the mean of the values, or an empty optional for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    default OptionalDouble avg(ToDoubleFunction<? super T> value) {
        return ListAggregates.avg(this, value);
    }

    /**
     * Picks the middle double value of the list, in {@link Double} order.
     *
     * <p>The values are sorted in {@link Double} order, so {@code NaN} counts as the largest
     * value and sorts last, and {@code -0.0} sorts before {@code 0.0}. An odd count returns the
     * middle value. An even count returns the mean of the two middle values by a rule that
     * cannot overflow for finite values: the values -{@link Double#MAX_VALUE} and
     * {@link Double#MAX_VALUE} give 0.0. The result is always a double, so the values 0 and 3
     * give 1.5 and the values 1 and 3 give 2.0. Two equal infinite middle values give that
     * infinity. Opposite infinite middle values give {@code NaN}, and an infinite middle value
     * with a finite partner gives that infinity, so the values {@code -Infinity} and {@code 5}
     * give {@code -Infinity}. Because {@code NaN} counts as the largest value, the result may be
     * finite while a {@code NaN} is present. An empty list gives an empty
     * {@link OptionalDouble}. The list is not changed. Storage grows with the element count, one
     * double per element. Null elements reach the callback, and a null {@code Integer} unboxed
     * in the callback throws
     * {@link NullPointerException}.
     *
     * @param value the function that gives the double value of one element
     * @return the middle of the values, or an empty optional for an empty list
     * @throws NullPointerException if {@code value} is null
     */
    default OptionalDouble median(ToDoubleFunction<? super T> value) {
        return ListAggregates.median(this, value);
    }

    /**
     * Finds the smallest key value of the list, in {@link Comparable} order.
     *
     * <p>The result is the key value, not the element. For example, the keys 3, 1 and 2 give 1.
     * The order is the one of {@link #sortedBy(Function)}: for {@link Double} keys {@code NaN}
     * counts as the largest value and {@code -0.0} comes before {@code 0.0}. The key function
     * runs once per element. A null key is skipped, so an empty list, or a list where every key
     * is null, gives an empty {@link Optional}. The first of equal keys is returned.
     * {@code min(x -> x)} gives the smallest element of a {@link Comparable} element type.
     * Null elements reach the callback. An exception of {@code compareTo} passes through.
     *
     * @param <K> the key type
     * @param key the function that gives the key of one element
     * @return the smallest key, or an empty optional when there is no non-null key
     * @throws NullPointerException if {@code key} is null
     */
    default <K extends Comparable<? super K>> Optional<K> min(
            Function<? super T, ? extends K> key) {
        return ListAggregates.min(this, key);
    }

    /**
     * Finds the largest key value of the list, in {@link Comparable} order.
     *
     * <p>The result is the key value, not the element. For example, the keys 3, 1 and 2 give 3.
     * The order is the one of {@link #sortedBy(Function)}: for {@link Double} keys {@code NaN}
     * counts as the largest value and {@code -0.0} comes before {@code 0.0}. The key function
     * runs once per element. A null key is skipped, so an empty list, or a list where every key
     * is null, gives an empty {@link Optional}. The first of equal keys is returned.
     * {@code max(x -> x)} gives the largest element of a {@link Comparable} element type.
     * Null elements reach the callback. An exception of {@code compareTo} passes through.
     *
     * @param <K> the key type
     * @param key the function that gives the key of one element
     * @return the largest key, or an empty optional when there is no non-null key
     * @throws NullPointerException if {@code key} is null
     */
    default <K extends Comparable<? super K>> Optional<K> max(
            Function<? super T, ? extends K> key) {
        return ListAggregates.max(this, key);
    }

    /**
     * Finds the most common elements of the list, counted by sameness.
     *
     * <p>Elements are grouped by {@code equals}, or by the key of {@code sameness} in a subclass
     * of {@link AbstractEnumerableList}, which must be a pure function. The result holds the
     * first-seen element of every group with the highest count, in first-seen order. For example,
     * {@code [1, 2, 2, 3, 3]} gives {@code [2, 3]}, and a list of distinct elements gives all of
     * them. Null elements are skipped, so an empty list, or a list of only nulls, gives an empty
     * list.
     *
     * <p>A subclass of {@link AbstractEnumerableList} gets the result from {@code newList},
     * called once per call, also for an empty result. Otherwise the result is a plain read-only
     * list, never the receiver.
     *
     * @return a list of the most common elements
     * @throws DiwanCollectionsNullCallbackResultException if
     *     {@code newList} returns {@code null}
     */
    default EnumerableList<T> mode() {
        return ListAggregates.mode(this);
    }

    /**
     * Finds the most common mapped values of the list.
     *
     * <p>Each element is mapped by the function and the values are grouped by {@code equals}.
     * The result holds the first-seen value of every group with the highest count, in first-seen
     * order. For example, the lengths of {@code ["a", "bb", "cc", "d"]} give {@code [1, 2]}.
     * A null value is skipped, so an empty list, or a list where every value is null, gives an
     * empty list. Null elements reach the callback.
     *
     * <p>The result is a plain read-only list, whatever the subclass; {@code newList} is not
     * called.
     *
     * @param <K> the value type
     * @param value the function that gives the value of one element
     * @return a list of the most common values
     * @throws NullPointerException if {@code value} is null
     */
    default <K> EnumerableList<K> mode(Function<? super T, ? extends K> value) {
        return ListAggregates.mode(this, value);
    }

    /**
     * Gives the share of the elements that pass the test, as a percentage.
     *
     * <p>The share is the matches over the size times 100, an exact division rounded half-up to
     * the scale and then converted to a double. For example, 23 matches in 40 elements at scale 0
     * give 58.0. The scale is required. The work does not grow with the scale: digits a double
     * cannot hold are not computed, and the result is the same.
     * {@link #percentageDecimal(Predicate, int)} is the exact {@link BigDecimal} form.
     * An empty list gives an empty {@link OptionalDouble}, after the scale check.
     * The test sees null elements and is called once per element.
     *
     * @param test the test that picks the counted elements
     * @param scale the number of decimal digits to round to
     * @return the percentage, or an empty optional for an empty list
     * @throws NullPointerException if {@code test} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below zero
     */
    default OptionalDouble percentage(Predicate<? super T> test, int scale) {
        return ListAggregates.percentage(this, test, scale);
    }

    /**
     * Gives the share of the elements that pass the test, as an exact percentage rounded half-up.
     *
     * <p>The share is the matches times 100 over the size, as a {@link BigDecimal} with exactly
     * the asked scale. For example, 1 match in 3 elements at scale 2 gives 33.33. An empty list
     * gives an empty {@link Optional}, after the argument checks. A scale below zero throws
     * before the list is read. The test sees null elements and is called
     * once per element. Neither {@code newList} nor sameness is called. {@code percentage} is the
     * double form.
     *
     * <p>The scale is the caller's size request and is not capped: a huge scale may take long or
     * exhaust memory, and {@code Integer.MAX_VALUE} throws the JDK {@link ArithmeticException}.
     *
     * @param test the test that picks the counted elements
     * @param scale the number of decimal digits to keep
     * @return the percentage, or an empty optional for an empty list
     * @throws NullPointerException if {@code test} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below zero
     * @throws ArithmeticException if the scale is one the JDK cannot build
     */
    default Optional<BigDecimal> percentageDecimal(Predicate<? super T> test, int scale) {
        return ListAggregates.percentageDecimal(this, test, scale, RoundingMode.HALF_UP);
    }

    /**
     * Gives the share of the elements that pass the test, as an exact percentage with a rounding
     * mode.
     *
     * <p>The share is the matches times 100 over the size, as a {@link BigDecimal} with exactly
     * the asked scale, rounded by {@code mode}. For example, 1 match in 3 elements at scale 2
     * gives 33.33 with {@code HALF_UP}. With {@code UNNECESSARY} an exact share is returned and
     * a share that needs rounding throws the JDK {@link ArithmeticException}. An empty list
     * gives an empty {@link Optional}, after the argument checks. A scale below zero throws
     * before the list is read. The test sees null elements and is called once per element.
     * Neither {@code newList} nor sameness is called. {@code percentage} is the double form.
     *
     * <p>The scale is the caller's size request and is not capped: a huge scale may take long or
     * exhaust memory, and {@code Integer.MAX_VALUE} throws the JDK {@link ArithmeticException}.
     *
     * @param test the test that picks the counted elements
     * @param scale the number of decimal digits to keep
     * @param mode the rounding mode
     * @return the percentage, or an empty optional for an empty list
     * @throws NullPointerException if {@code test} or {@code mode} is null
     * @throws DiwanCollectionsScaleTooSmallException if {@code scale} is
     *     below zero
     * @throws ArithmeticException if {@code mode} is {@code UNNECESSARY} and rounding is needed,
     *     or the scale is one the JDK cannot build
     */
    default Optional<BigDecimal> percentageDecimal(
            Predicate<? super T> test, int scale, RoundingMode mode) {
        return ListAggregates.percentageDecimal(this, test, scale, mode);
    }

    /**
     * Folds the elements into one value, starting from the initial value.
     *
     * <p>The step receives the carry and the next element, in list order. Its result becomes
     * the next carry, so {@code reduce(0, (sum, n) -> sum + n)} on the list {@code [1, 2, 3]}
     * gives 6. The initial value is required and may be {@code null}. An empty list returns the
     * initial value and never calls the step. A step may return {@code null}, and that null is
     * passed to the next step as the carry. A {@code null} element is passed to the step like
     * any other. The list is read in one pass, and there is no key argument and no
     * one-argument form.
     *
     * @param <R> the result type
     * @param initial the value the fold starts from, may be {@code null}
     * @param step the function that combines the carry with each element
     * @return the last carry, or {@code initial} for an empty list
     * @throws NullPointerException if {@code step} is {@code null}
     */
    default <R> R reduce(R initial, BiFunction<? super R, ? super T, ? extends R> step) {
        return ListFlow.reduce(this, initial, step);
    }

    /**
     * Tells whether every element passes the test.
     *
     * <p>The walk stops at the first element the test rejects, so later elements are not
     * tested. An empty list gives {@code true}, because no element fails. A caller who means
     * at least one element and all of them passing adds {@code isNotEmpty()}. A {@code null}
     * element is passed to the test like any other.
     *
     * @param test the test each element must pass
     * @return {@code true} for an empty list or when every element passes, {@code false} at
     *     the first element that fails
     * @throws NullPointerException if {@code test} is {@code null}
     */
    default boolean every(Predicate<? super T> test) {
        return ListFlow.every(this, test);
    }

    /**
     * Maps each element to its index, so the element becomes the key and the index the value.
     *
     * <p>The keys keep list order. A repeated element keeps the position of its first
     * occurrence and takes the index of its last one. A {@code null} element becomes a
     * {@code null} key. The list is not changed, and no new list is built.
     *
     * @return a read-only map from each element to its last index
     */
    default EnumerableMap<T, Integer> flip() {
        return ListKeying.flip(this);
    }

    /**
     * Builds the read-only map of the pairs the mapper returns for each element, in list order.
     *
     * <p>A later equal key replaces the value and keeps its first position. The list is not
     * changed.
     *
     * @param <K> the key type of the result
     * @param <V> the value type of the result
     * @param mapper the function from an element to the pairs to add
     * @return a new read-only map of the collected pairs
     * @throws NullPointerException if {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the mapper
     *     returns {@code null}
     */
    default <K, V> EnumerableMap<K, V> mapWithKeys(
            Function<? super T, ? extends Map<? extends K, ? extends V>> mapper) {
        return ListKeying.mapWithKeys(this, mapper);
    }

    /**
     * Keys each element by the function, so the element becomes the value of its key.
     *
     * <p>A later element with an equal key replaces the earlier one and keeps the first
     * position. A {@code null} key is kept as a key. The function runs once per element, in
     * list order. The list is not changed.
     *
     * @param <K> the key type of the result
     * @param key the function that gives the key of an element
     * @return a new read-only map from each key to the last element with that key
     * @throws NullPointerException if {@code key} is {@code null}
     */
    default <K> EnumerableMap<K, T> keyBy(Function<? super T, ? extends K> key) {
        return ListKeying.keyBy(this, key);
    }

    /**
     * Counts how many times each element appears, with the element as its key.
     *
     * <p>The keys keep the order in which each element first appears. A {@code null} element
     * is counted under a {@code null} key. The counts are {@link Long} values. The list is not
     * changed.
     *
     * @return a new read-only map from each element to the number of times it appears
     */
    default EnumerableMap<T, Long> countBy() {
        return ListKeying.countBy(this);
    }

    /**
     * Counts the elements per key, where the function gives the key of an element.
     *
     * <p>The keys keep the order in which each key first appears. A {@code null} key is counted
     * under a {@code null} key. The function runs once per element, in list order. The list is
     * not changed.
     *
     * @param <K> the key type of the result
     * @param key the function that gives the key of an element
     * @return a new read-only map from each key to the number of elements with that key
     * @throws NullPointerException if {@code key} is {@code null}
     */
    default <K> EnumerableMap<K, Long> countBy(Function<? super T, ? extends K> key) {
        return ListKeying.countBy(this, key);
    }

    /**
     * Groups the elements by a function of each element, in first-seen key order.
     *
     * <p>Each group keeps the list order of its elements, and a {@code null} key is allowed. The
     * function runs once per element, in list order. On a subclass of
     * {@link AbstractEnumerableList} each group is built by
     * {@link AbstractEnumerableList#newList(List)}, one call per group in key order with a fresh
     * working list; on a plain list the groups are plain read-only lists. The outer map is
     * always plain. The list is not changed.
     *
     * @param <K> the key type
     * @param key the function that gives the group key of an element
     * @return a new read-only map from each key to its group
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if a
     *     {@code newList} override returns {@code null}
     */
    @Override
    default <K> EnumerableMap<K, EnumerableList<T>> groupBy(Function<? super T, ? extends K> key) {
        return ListKeying.groupBy(this, this, key);
    }
}
