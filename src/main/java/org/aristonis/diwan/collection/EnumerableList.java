// --- about start ---
// desc: The public list API: factories, lookups and every list operation as default members; the loops live in the List* helpers.
// outline: factories, lookups, sort and set, transform, text
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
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
 * <p>The members that return a list return a new read-only list and never change the receiver. On
 * a subtype of EnumerableList the result is a plain EnumerableList and keeps none of the subtype's
 * extra members.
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
     * @throws DiwanCollectionsException with code {@code RANGE_TOO_LARGE} if the range has more
     *     than {@link Integer#MAX_VALUE} values
     */
    static EnumerableList<Integer> range(int from, int to) {
        long size = Math.abs((long) to - from) + 1;
        if (size > Integer.MAX_VALUE) {
            throw CollectionErrors.rangeTooLarge(from, to);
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
     * @throws ItemNotFoundException with code {@code ITEM_NOT_FOUND} if the list is empty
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
     * @throws ItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element matches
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
     * @throws ItemNotFoundException with code {@code ITEM_NOT_FOUND} if the list is empty
     * @throws MultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND} if the list has
     *     more than one element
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
     * @throws ItemNotFoundException with code {@code ITEM_NOT_FOUND} if no element matches
     * @throws MultipleItemsFoundException with code {@code MULTIPLE_ITEMS_FOUND} if more than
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

    /**
     * Returns the elements sorted by a key, smallest key first.
     *
     * <p>The sort is stable, so elements with equal keys keep their order. The key is computed once
     * per element. Use {@link #sortBy(Function, SortDirection)} for descending order;
     * nulls-first and multi-key orders go through {@link #sortUsing(Comparator)}.
     *
     * <p>On a subclass of {@link AbstractEnumerableList} the result is built by
     * {@link AbstractEnumerableList#newList(List)}.
     *
     * @param <K> the key type
     * @param key the function that gives the key of an element
     * @return a new read-only list with the elements in ascending key order
     * @throws NullPointerException if {@code key} is {@code null}
     * @throws DiwanCollectionsException with code {@code NULL_SORT_KEY} if {@code key} returns
     *     {@code null} for an element; the context names the index of that element
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
     *     {@code newList} override returns {@code null}
     */
    default <K extends Comparable<? super K>> EnumerableList<T> sortBy(
            Function<? super T, ? extends K> key) {
        return ListSorting.sortBy(this, key, SortDirection.ASC);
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
     * @throws DiwanCollectionsException with code {@code NULL_SORT_KEY} if {@code key} returns
     *     {@code null} for an element; the context names the index of that element
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
     *     {@code newList} override returns {@code null}
     */
    default <K extends Comparable<? super K>> EnumerableList<T> sortBy(
            Function<? super T, ? extends K> key, SortDirection direction) {
        return ListSorting.sortBy(this, key, direction);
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> reject(Predicate<? super T> test) {
        return ListReshaping.reject(this, test);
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
     * @throws DiwanCollectionsException with code {@code NULL_FLAT_MAP_RESULT} if {@code mapper}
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if {@code callback}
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if the chosen
     *     transformation returns {@code null}
     */
    default EnumerableList<T> applyWhen(
            boolean condition, UnaryOperator<EnumerableList<T>> callback,
            UnaryOperator<EnumerableList<T>> otherwise) {
        return ListFlow.applyWhen(this, condition, callback, otherwise);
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if {@code callback}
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if the chosen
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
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
     * @throws DiwanCollectionsException with code {@code NULL_CALLBACK_RESULT} if a
     *     {@code newList} override returns {@code null}
     */
    default EnumerableList<T> reverse() {
        return ListReshaping.reverse(this);
    }

    /**
     * Combines this list with another iterable pair by pair through a function.
     *
     * <p>The longer side decides the length of the result. The combiner receives {@code null}
     * for the side that has run out, and a {@code null} element is passed as it is. Two empty
     * sides give an empty list, and both iterables are read once. To combine more than two lists,
     * chain {@code zip} calls.
     *
     * <p>The result is a plain {@link EnumerableList}, whatever the subclass.
     *
     * @param other the iterable that gives the right side of each pair, read once
     * @param combiner the function that builds one result from a left and a right element
     * @param <U> the element type of the other iterable
     * @param <R> the element type of the result
     * @return a new list with one combined element per pair
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    default <U, R> EnumerableList<R> zip(
            Iterable<? extends U> other, BiFunction<? super T, ? super U, ? extends R> combiner) {
        return ListCombining.zip(this, other, combiner);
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
     * @throws DiwanCollectionsException with code {@code PAD_SIZE_TOO_LARGE} if the size is too
     *     large for a list, including {@link Integer#MIN_VALUE} and {@link Integer#MAX_VALUE}
     */
    default EnumerableList<T> pad(int size, T value) {
        return ListReshaping.pad(this, size, value);
    }
}
