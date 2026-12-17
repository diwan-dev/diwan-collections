// --- about start ---
// desc: The list-side keyed operations behind EnumerableList and the Enumerable groupBy.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;

/**
 * Holds the keyed operations that start from a list. The class has no state and is never
 * instantiated. It calls {@link MapKeying} to wrap its result, and {@link MapKeying} never
 * calls it back.
 */
public final class ListKeying {

    private ListKeying() {
    }

    /**
     * Maps each element of the list to its index, in list order.
     *
     * <p>A repeated element keeps its first position in the key order and takes the index of
     * its last occurrence. A {@code null} element becomes a {@code null} key. The source list
     * is read and never changed.
     *
     * @param <T> the element type
     * @param source the list whose elements become the keys
     * @return a read-only map from each element to its last index
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <T> EnumerableMap<T, Integer> flip(List<T> source) {
        Objects.requireNonNull(source, "source");
        LinkedHashMap<T, Integer> fresh = new LinkedHashMap<>();
        for (int index = 0; index < source.size(); index++) {
            fresh.put(source.get(index), index);
        }
        return MapKeying.result(fresh);
    }

    /**
     * Builds the read-only map of the pairs the mapper returns for each element, in list order.
     *
     * <p>A later equal key replaces the value and keeps its first position. The source list is
     * read and never changed.
     *
     * @param <T> the element type
     * @param <K> the key type of the result
     * @param <V> the value type of the result
     * @param source the list to read
     * @param mapper the function from an element to the pairs to add
     * @return a new read-only map of the collected pairs
     * @throws NullPointerException if {@code source} or {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the mapper
     *     returns {@code null}
     */
    public static <T, K, V> EnumerableMap<K, V> mapWithKeys(List<T> source,
            Function<? super T, ? extends Map<? extends K, ? extends V>> mapper) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(mapper, "mapper");
        LinkedHashMap<K, V> fresh = new LinkedHashMap<>();
        for (T element : source) {
            MapKeying.writePairs(fresh, mapper.apply(element));
        }
        return MapKeying.result(fresh);
    }

    /**
     * Keys each element of the list by the function, so the element becomes the value.
     *
     * <p>A later element with an equal key replaces the earlier one and keeps the first
     * position. A {@code null} key is kept as a key. The function runs once per element, in
     * list order. The source list is read and never changed.
     *
     * @param <T> the element type
     * @param <K> the key type of the result
     * @param source the list whose elements become the values
     * @param key the function that gives the key of an element
     * @return a new read-only map from each key to the last element with that key
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     */
    public static <T, K> EnumerableMap<K, T> keyBy(List<T> source,
            Function<? super T, ? extends K> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K, T> fresh = new LinkedHashMap<>();
        for (T element : source) {
            fresh.put(key.apply(element), element);
        }
        return MapKeying.result(fresh);
    }

    /**
     * Counts how many times each element appears in the list, with the element as its key.
     *
     * <p>The keys keep the order in which each element first appears. A {@code null} element
     * is counted under a {@code null} key. The counts are {@link Long} values. The source list
     * is read and never changed.
     *
     * @param <T> the element type
     * @param source the list whose elements are counted
     * @return a new read-only map from each element to the number of times it appears
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <T> EnumerableMap<T, Long> countBy(List<T> source) {
        return countBy(source, Function.identity());
    }

    /**
     * Counts the elements of the list per key, where the function gives the key of an element.
     *
     * <p>The keys keep the order in which each key first appears. A {@code null} key is counted
     * under a {@code null} key. The function runs once per element, in list order. The source
     * list is read and never changed.
     *
     * @param <T> the element type
     * @param <K> the key type of the result
     * @param source the list whose elements are counted
     * @param key the function that gives the key of an element
     * @return a new read-only map from each key to the number of elements with that key
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     */
    public static <T, K> EnumerableMap<K, Long> countBy(List<T> source,
            Function<? super T, ? extends K> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K, Long> counts = new LinkedHashMap<>();
        for (T element : source) {
            MapKeying.tally(counts, key.apply(element));
        }
        return MapKeying.result(counts);
    }

    /**
     * Groups the elements of a sequence by the function, in first-seen key order.
     *
     * <p>Each group keeps the source order of its elements. A {@code null} key is an ordinary
     * key. The function runs once per element, in iteration order, before any group is built.
     * With a hook source, each group is built through that list's {@code newList} hook, one
     * call per group in key order; without one, each group is a plain read-only list. The
     * outer map is always plain. The source is read and never changed.
     *
     * @param <T> the element type
     * @param <K> the key type of the result
     * @param source the sequence to group
     * @param hookSource the list whose {@code newList} hook builds each group, or {@code null}
     *     for plain lists
     * @param key the function that gives the group key of an element
     * @return a new read-only map from each key to its group
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the
     *     {@code newList} hook returns {@code null}
     */
    public static <T, K> EnumerableMap<K, EnumerableList<T>> groupBy(Iterable<T> source,
            List<T> hookSource, Function<? super T, ? extends K> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K, ArrayList<T>> working = new LinkedHashMap<>();
        for (T element : source) {
            MapKeying.addToGroup(working, key.apply(element), element);
        }
        return MapKeying.groupsOf(working, hookSource);
    }
}
