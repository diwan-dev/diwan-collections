// --- about start ---
// desc: Sorting work behind the sort members of EnumerableList.
// outline: sortedBy, sortUsing
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.SortDirection;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullSortKeyException;

/** Holds the sorting work behind the sort members of {@link EnumerableList}. */
public final class ListSorting {

    private ListSorting() {
    }

    /**
     * Returns a new list ordered by a key taken from each element.
     *
     * @param source the list to sort; it is not changed
     * @param key the function that reads the sort key of an element
     * @param direction the sort direction
     * @param <T> the element type
     * @param <K> the key type
     * @return a new read-only list in key order; elements with equal keys keep their order
     * @throws NullPointerException if {@code key} or {@code direction} is {@code null}
     * @throws DiwanCollectionsNullSortKeyException if {@code key} returns
     *         {@code null} for an element
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T, K extends Comparable<? super K>> EnumerableList<T> sortedBy(
            List<T> source, Function<? super T, ? extends K> key, SortDirection direction) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(direction, "direction");
        List<Keyed<T, K>> keyed = new ArrayList<>(source.size());
        int index = 0;
        for (T element : source) {
            K elementKey = key.apply(element);
            if (elementKey == null) {
                throw new DiwanCollectionsNullSortKeyException("sortedBy", index);
            }
            keyed.add(new Keyed<>(element, elementKey));
            index++;
        }
        Comparator<K> order = keyOrder(direction);
        keyed.sort((left, right) -> order.compare(left.key, right.key));
        List<T> result = new ArrayList<>(keyed.size());
        for (Keyed<T, K> entry : keyed) {
            result.add(entry.element);
        }
        return ListResults.keep(source, result, "sortedBy");
    }

    /**
     * Returns the comparator that orders sort keys in the given direction.
     *
     * @param direction the sort direction
     * @param <K> the key type
     * @return a comparator for keys in {@code direction} order
     * @throws NullPointerException if {@code direction} is {@code null}
     */
    static <K extends Comparable<? super K>> Comparator<K> keyOrder(SortDirection direction) {
        Objects.requireNonNull(direction, "direction");
        // A reversed comparator on a stable sort, not a reversed result,
        // so ties keep receiver order.
        return direction == SortDirection.ASC
                ? Comparator.<K>naturalOrder()
                : Comparator.<K>reverseOrder();
    }

    /**
     * Returns a new list ordered by a comparator.
     *
     * @param source the list to sort; it is not changed
     * @param order the comparator that orders the elements
     * @param <T> the element type
     * @return a new read-only list in comparator order; elements the comparator ties keep their
     *         order
     * @throws NullPointerException if {@code order} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    public static <T> EnumerableList<T> sortUsing(List<T> source, Comparator<? super T> order) {
        Objects.requireNonNull(order, "order");
        List<T> copy = ListReshaping.copyOf(source);
        copy.sort(order);
        return ListResults.keep(source, copy, "sortUsing");
    }

    /** One element paired with its sort key, so each key is computed once. */
    private static final class Keyed<T, K> {
        private final T element;
        private final K key;

        private Keyed(T element, K key) {
            this.element = element;
            this.key = key;
        }
    }
}
