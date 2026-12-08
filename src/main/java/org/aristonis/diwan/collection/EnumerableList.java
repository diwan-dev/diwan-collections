package org.aristonis.diwan.collection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * A read-only {@link List} that is also an {@link Enumerable}.
 *
 * <p>Every method that would change the list throws {@link UnsupportedOperationException}. The
 * {@link #stream()}, {@link #count()} and {@link #isEmpty()} methods are resolved here so that the
 * {@code List} and {@code Enumerable} contracts agree. An implementation normally extends
 * {@link AbstractEnumerableList}, which supplies the read-only behaviour, and provides
 * {@code get(int)} and {@code size()}.
 *
 * @param <T> the element type
 */
public interface EnumerableList<T> extends List<T>, Enumerable<T> {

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
     * already one this method returned.
     *
     * <p>The copy keeps {@code null} elements and the order of the source; later changes to the
     * source do not show in the result.
     *
     * @param elements the elements to copy; it may hold {@code null} elements
     * @param <T> the element type
     * @return a new read-only list with the same elements
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    static <T> EnumerableList<T> of(List<? extends T> elements) {
        if (elements instanceof CopiedEnumerableList) {
            @SuppressWarnings("unchecked")
            EnumerableList<T> same = (EnumerableList<T>) elements;
            return same;
        }
        return new CopiedEnumerableList<>(elements);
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
        // Copied element by element: handing the varargs array to another method fails -Xlint:varargs.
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
     * @throws IllegalArgumentException if the range has more than {@link Integer#MAX_VALUE} values
     */
    static EnumerableList<Integer> range(int from, int to) {
        long size = Math.abs((long) to - from) + 1;
        if (size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Range from " + from + " to " + to + " has more than 2147483647 values.");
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
     * @throws ItemNotFoundException if the list is empty
     */
    default T firstOrFail() {
        if (isEmpty()) {
            throw new ItemNotFoundException();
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
     * @throws ItemNotFoundException if no element matches
     */
    default T firstOrFail(Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        for (T element : this) {
            if (test.test(element)) {
                return element;
            }
        }
        throw new ItemNotFoundException();
    }

    /**
     * Returns the only element, failing unless the list has exactly one.
     *
     * @return the only element, which may be {@code null}
     * @throws ItemNotFoundException if the list is empty
     * @throws MultipleItemsFoundException if the list has more than one element
     */
    default T sole() {
        int size = size();
        if (size == 0) {
            throw new ItemNotFoundException();
        }
        if (size > 1) {
            throw new MultipleItemsFoundException(size);
        }
        return get(0);
    }

    /**
     * Returns the only element that passes a test, failing unless exactly one does.
     *
     * <p>The whole list is scanned to count the matches. A {@code null} element that passes the
     * test counts as a match.
     *
     * @param test the test applied to each element
     * @return the only matching element, which may be {@code null}
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws ItemNotFoundException if no element matches
     * @throws MultipleItemsFoundException if more than one element matches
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
            throw new ItemNotFoundException();
        }
        if (matches > 1) {
            throw new MultipleItemsFoundException(matches);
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
}
