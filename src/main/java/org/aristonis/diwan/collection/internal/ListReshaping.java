// --- about start ---
// desc: Reshapes a list into a new one.
// outline: filter, reject, ofType, map, flatMap, pluck, partition, reverse, shuffled, pad
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullFlatMapResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPadSizeTooLargeException;
import org.aristonis.diwan.collection.list.Partition;

/** The loops that split, filter, map, flatten, reverse, shuffle and pad a list. */
public final class ListReshaping {

    /** The one list ceiling of {@code internal}: the most elements a list is built with. */
    static final int MAX_LIST_SIZE = Integer.MAX_VALUE - 8;

    private ListReshaping() {
    }

    /**
     * Splits the source into the elements that pass the test and the ones that fail it.
     *
     * @param source the list to split
     * @param test the condition, called once per element
     * @param <T> the element type
     * @return both parts, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> Partition<T> partition(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        List<T> passed = new ArrayList<>();
        List<T> failed = new ArrayList<>();
        for (T element : source) {
            if (test.test(element)) {
                passed.add(element);
            } else {
                failed.add(element);
            }
        }
        return new Partition<>(
                ListResults.keep(source, passed, "partition"),
                ListResults.keep(source, failed, "partition"));
    }

    /**
     * Keeps the elements that are instances of a class, as a list of that class.
     *
     * <p>The result is always a plain read-only list; the {@code newList} hook of the source is
     * never called, because the element type changes. A {@code null} element is dropped, and a
     * primitive class matches nothing.
     *
     * @param source the list to read
     * @param type the class an element must be an instance of
     * @param <T> the element type
     * @param <R> the result element type
     * @return the matching elements, in source order
     * @throws NullPointerException if {@code type} is {@code null}
     */
    public static <T, R> EnumerableList<R> ofType(List<T> source, Class<R> type) {
        Objects.requireNonNull(type, "type");
        List<R> out = new ArrayList<>();
        for (T element : source) {
            if (type.isInstance(element)) {
                out.add(type.cast(element));
            }
        }
        return EnumerableList.of(out);
    }

    /**
     * Builds a list of the value the function reads from each element.
     *
     * @param source the list to read
     * @param property the function applied to each element
     * @param <T> the element type
     * @param <R> the result element type
     * @return the results, in source order
     * @throws NullPointerException if {@code property} is {@code null}
     */
    public static <T, R> EnumerableList<R> pluck(
            List<T> source, Function<? super T, ? extends R> property) {
        Objects.requireNonNull(property, "property");
        return mapEach(source, property);
    }

    /**
     * Builds a list of the result of the mapper applied to each element.
     *
     * @param source the list to read
     * @param mapper the function applied to each element
     * @param <T> the element type
     * @param <R> the result element type
     * @return the results, in source order
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    public static <T, R> EnumerableList<R> map(
            List<T> source, Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return mapEach(source, mapper);
    }

    /**
     * Keeps the elements that pass the test.
     *
     * @param source the list to read
     * @param test the condition, called once per element
     * @param <T> the element type
     * @return the elements that pass, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> filter(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return select(source, test, true, "filter");
    }

    /**
     * Drops the elements that pass the test.
     *
     * @param source the list to read
     * @param test the condition, called once per element
     * @param <T> the element type
     * @return the elements that fail, in source order
     * @throws NullPointerException if {@code test} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> reject(List<T> source, Predicate<? super T> test) {
        Objects.requireNonNull(test, "test");
        return select(source, test, false, "reject");
    }

    /**
     * Maps each element to an iterable and joins the results into one list.
     *
     * @param source the list to read
     * @param mapper the function that turns an element into an iterable
     * @param <T> the element type
     * @param <R> the result element type
     * @return every mapped element, in source order
     * @throws NullPointerException if {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullFlatMapResultException if {@code mapper} returns {@code null}
     */
    public static <T, R> EnumerableList<R> flatMap(
            List<T> source, Function<? super T, ? extends Iterable<? extends R>> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        List<R> out = new ArrayList<>();
        int index = 0;
        for (T element : source) {
            Iterable<? extends R> part = mapper.apply(element);
            if (part == null) {
                throw new DiwanCollectionsNullFlatMapResultException(index);
            }
            for (R item : part) {
                out.add(item);
            }
            index++;
        }
        return EnumerableList.of(out);
    }

    /**
     * Copies the source into a new mutable list.
     *
     * @param source the list to copy
     * @param <T> the element type
     * @return a working copy the caller may change
     */
    static <T> List<T> copyOf(List<T> source) {
        // EnumerableList.of returns the same instance for a list it already made,
        // so a source cannot be handed to it and changed.
        return new ArrayList<>(source);
    }

    /**
     * Builds a list of the elements in reverse order.
     *
     * @param source the list to read
     * @param <T> the element type
     * @return the elements, last to first
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> reverse(List<T> source) {
        List<T> copy = copyOf(source);
        Collections.reverse(copy);
        return ListResults.keep(source, copy, "reverse");
    }

    /**
     * Builds a list of the elements in random order.
     *
     * @param source the list to read
     * @param random the generator that picks the order
     * @param <T> the element type
     * @return the elements, shuffled by {@code random}
     * @throws NullPointerException if {@code random} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> shuffled(List<T> source, Random random) {
        Objects.requireNonNull(random, "random");
        List<T> copy = copyOf(source);
        Collections.shuffle(copy, random);
        return ListResults.keep(source, copy, "shuffled");
    }

    /**
     * Builds a list grown to the requested size with a value, at the end for a positive size
     * and at the start for a negative one.
     *
     * @param source the list to read
     * @param size the target size; its sign picks the side that is padded
     * @param value the value added, which may be {@code null}
     * @param <T> the element type
     * @return a copy of the source when its size already reaches the target, otherwise the
     *     padded list
     * @throws DiwanCollectionsPadSizeTooLargeException if the target size is too large
     */
    public static <T> EnumerableList<T> pad(List<T> source, int size, T value) {
        // A long, because the magnitude of Integer.MIN_VALUE does not fit in an int.
        long magnitude = size < 0 ? -(long) size : size;
        if (magnitude <= source.size()) {
            return EnumerableList.of(copyOf(source));
        }
        if (magnitude > MAX_LIST_SIZE) {
            throw new DiwanCollectionsPadSizeTooLargeException(size);
        }
        int missing = (int) magnitude - source.size();
        List<T> out = new ArrayList<>((int) magnitude);
        if (size < 0) {
            addRepeated(out, value, missing);
        }
        out.addAll(source);
        if (size > 0) {
            addRepeated(out, value, missing);
        }
        return EnumerableList.of(out);
    }

    private static <T> void addRepeated(List<T> target, T value, int count) {
        for (int i = 0; i < count; i++) {
            target.add(value);
        }
    }

    private static <T, R> EnumerableList<R> mapEach(
            List<T> source, Function<? super T, ? extends R> function) {
        List<R> out = new ArrayList<>(source.size());
        for (T element : source) {
            out.add(function.apply(element));
        }
        return EnumerableList.of(out);
    }

    private static <T> EnumerableList<T> select(
            List<T> source, Predicate<? super T> test, boolean keepWhen, String operation) {
        List<T> out = new ArrayList<>();
        for (T element : source) {
            if (test.test(element) == keepWhen) {
                out.add(element);
            }
        }
        return ListResults.keep(source, out, operation);
    }
}
