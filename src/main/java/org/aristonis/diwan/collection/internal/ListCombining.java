// --- about start ---
// desc: Combines a list with another iterable.
// outline: concat, zip
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.internal.lazy.LazyView;

/**
 * Holds the loops that combine a list with another iterable, for {@code EnumerableList.concat}
 * and {@code zip}.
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
     * Combines the elements of the list and another iterable pair by pair.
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
    public static <T, U, R> EnumerableList<R> zip(List<T> source, Iterable<? extends U> other,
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
}
