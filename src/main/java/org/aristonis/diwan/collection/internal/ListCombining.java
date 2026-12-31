// --- about start ---
// desc: Combines a list with another iterable or with other lists.
// outline: concat, zip, zipAll, crossJoin
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsProductTooLargeException;
import org.aristonis.diwan.collection.internal.lazy.LazyView;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Holds the loops that combine a list with another iterable, for {@code EnumerableList.concat},
 * {@code zip}, {@code zipAll} and {@code crossJoin}.
 */
public final class ListCombining {

    private ListCombining() {
    }

    /**
     * Appends every element of another iterable to a copy of the list.
     *
     * @param source the list to extend
     * @param items the elements to append, read once
     * @param <T> element type
     * @return a new list holding the source elements followed by the appended ones
     * @throws NullPointerException if {@code items} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> concat(List<T> source, Iterable<? extends T> items) {
        Objects.requireNonNull(items, "items");
        List<T> out = ListReshaping.copyOf(source);
        for (T item : items) {
            out.add(item);
        }
        return ListResults.keep(source, out, "concat");
    }

    /**
     * Combines the elements of the list and another iterable pair by pair, up to the end of the
     * shorter input.
     *
     * @param source the list that gives the left side of each pair
     * @param other the iterable that gives the right side of each pair, read once
     * @param combiner the function that builds one result from a left and a right element
     * @param <T> element type of the list
     * @param <U> element type of the other iterable
     * @param <R> element type of the result
     * @return a new list with one combined element per pair, as long as the shorter input
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    public static <T, U, R> EnumerableList<R> zip(List<T> source, Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        Iterator<T> first = source.iterator();
        Iterator<? extends U> second = other.iterator();
        List<R> out = new ArrayList<>();
        try {
            while (first.hasNext() && second.hasNext()) {
                out.add(combiner.apply(first.next(), second.next()));
            }
        } catch (Throwable failure) {
            LazyView.abortIfOwn(second, failure);
            throw failure;
        }
        // The list can end first, and a lazy view closes its source only when its pass ends.
        LazyView.closeIfOwn(second);
        return ListBridge.keeping(out);
    }

    /**
     * Combines the elements of the list and another iterable pair by pair, up to the end of the
     * longer input.
     *
     * @param source the list that gives the left side of each pair
     * @param other the iterable that gives the right side of each pair, read once
     * @param combiner the function that builds one result from a left and a right element
     * @param <T> element type of the list
     * @param <U> element type of the other iterable
     * @param <R> element type of the result
     * @return a new list with one combined element per pair, as long as the longer input
     * @throws NullPointerException if {@code other} or {@code combiner} is {@code null}
     */
    public static <T, U, R> EnumerableList<R> zipAll(List<T> source, Iterable<? extends U> other,
            BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        Iterator<T> first = source.iterator();
        Iterator<? extends U> second = other.iterator();
        List<R> out = new ArrayList<>();
        // The side that has run out contributes null, so the result is as long as the longer
        // input. Each side is asked once per round and never again after it answered false.
        // A failure ends the other side's pass when it is a Diwan lazy view; a raw iterator is
        // left alone.
        try {
            boolean firstDone = false;
            boolean secondDone = false;
            while (true) {
                T left = null;
                U right = null;
                if (!firstDone) {
                    if (first.hasNext()) {
                        left = first.next();
                    } else {
                        firstDone = true;
                    }
                }
                if (!secondDone) {
                    if (second.hasNext()) {
                        right = second.next();
                    } else {
                        secondDone = true;
                    }
                }
                if (firstDone && secondDone) {
                    break;
                }
                out.add(combiner.apply(left, right));
            }
        } catch (Throwable failure) {
            LazyView.abortIfOwn(second, failure);
            throw failure;
        }
        return EnumerableList.of(out);
    }

    /**
     * Builds every combination of one item from the list and one item from each input list.
     *
     * <p>The list varies slowest and the last input fastest. The sizes are checked before any
     * element is read, the lists are copied once, and the sizes are checked again on the copies.
     *
     * @param source the list that gives the first item of each row
     * @param lists the lists that give the other items of each row, each read once
     * @param <T> the element type
     * @return a new read-only list of fresh read-only rows, empty when any input is empty
     * @throws NullPointerException if {@code lists} or one of its elements is {@code null}
     * @throws DiwanCollectionsProductTooLargeException if the row count is above the list ceiling
     */
    public static <T> EnumerableList<EnumerableList<T>> crossJoin(List<T> source,
            List<? extends List<? extends T>> lists) {
        Objects.requireNonNull(lists, "lists");
        List<List<? extends T>> inputs = new ArrayList<>();
        inputs.add(source);
        for (List<? extends T> list : lists) {
            inputs.add(Objects.requireNonNull(list, "lists element"));
        }
        if (rowCount(sizesOf(inputs)) == 0) {
            return ListBridge.keeping(new ArrayList<EnumerableList<T>>());
        }
        List<List<? extends T>> copies = new ArrayList<>(inputs.size());
        for (List<? extends T> input : inputs) {
            copies.add(ListReshaping.copyOf(input));
        }
        List<Integer> sizes = sizesOf(copies);
        int rows = rowCount(sizes);
        List<EnumerableList<T>> out = new ArrayList<>(rows);
        for (int row = 0; row < rows; row++) {
            List<T> items = new ArrayList<>(copies.size());
            int rest = row;
            for (int index = copies.size() - 1; index >= 0; index--) {
                int size = sizes.get(index);
                items.add(copies.get(index).get(rest % size));
                rest /= size;
            }
            Collections.reverse(items);
            out.add(ListBridge.keeping(items));
        }
        return ListBridge.keeping(out);
    }

    /**
     * Reads the size of every list once.
     *
     * @param lists the lists to measure
     * @return the sizes, in the order of the lists
     */
    private static List<Integer> sizesOf(List<? extends List<?>> lists) {
        List<Integer> sizes = new ArrayList<>(lists.size());
        for (List<?> list : lists) {
            sizes.add(list.size());
        }
        return sizes;
    }

    /**
     * Multiplies the sizes, with zero winning over the ceiling check.
     *
     * @param sizes the size of every list
     * @return the number of rows, zero when any size is zero
     * @throws DiwanCollectionsProductTooLargeException if the product is above the list ceiling
     */
    private static int rowCount(List<Integer> sizes) {
        if (sizes.contains(0)) {
            return 0;
        }
        int rows = 1;
        try {
            for (int size : sizes) {
                rows = Math.multiplyExact(rows, size);
            }
        } catch (ArithmeticException overflow) {
            throw new DiwanCollectionsProductTooLargeException(sizes);
        }
        if (rows > ListReshaping.MAX_LIST_SIZE) {
            throw new DiwanCollectionsProductTooLargeException(sizes);
        }
        return rows;
    }
}
