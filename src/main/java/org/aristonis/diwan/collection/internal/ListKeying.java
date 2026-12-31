// --- about start ---
// desc: The list-side keyed operations behind EnumerableList and the Enumerable groupBy.
// outline: flip, mapWithKeys, keyBy, countBy, groupBy, groupByValue, combine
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
import org.aristonis.diwan.collection.exception.DiwanCollectionsSizeMismatchException;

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
        return MapKeying.groupsOf(collect(source, key, Function.identity()), hookSource);
    }

    /**
     * Groups the values a function gives for each element by the key another function gives, in
     * first-seen key order.
     *
     * <p>Each group keeps the source order of its values. A {@code null} key and a {@code null}
     * value are kept as they are. For each element the key function runs first and the value
     * function second, once each, in iteration order, before any group is built. The groups are
     * plain read-only lists and the {@code newList} hook is never called, because the value type
     * differs from the element type. The source is read and never changed.
     *
     * @param <T> the element type
     * @param <K> the key type of the result
     * @param <V> the value type of the groups
     * @param source the sequence to group
     * @param key the function that gives the group key of an element
     * @param value the function that gives the value stored for an element
     * @return a new read-only map from each key to its read-only group of values
     * @throws NullPointerException if {@code source}, {@code key} or {@code value} is
     *     {@code null}
     */
    public static <T, K, V> EnumerableMap<K, EnumerableList<V>> groupByValue(
            Iterable<T> source, Function<? super T, ? extends K> key,
            Function<? super T, ? extends V> value) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        return MapKeying.groupsOf(collect(source, key, value), null);
    }

    /**
     * Pairs each key with the value at the same position, in key order.
     *
     * <p>This class builds the map because the result is a map built from the list, while
     * {@code ListCombining} builds lists. The sizes are compared before any element is read.
     * This list and the values are then each copied once, and the sizes of the copies are
     * compared again, so a list whose {@code size()} differs from what it yields never reaches
     * an index error. A later duplicate key keeps its first position and takes the later value.
     * A {@code null} key and a {@code null} value are ordinary entries. Both lists are read once
     * and never changed.
     *
     * @param <T> the key type
     * @param <V> the value type
     * @param keys the list whose elements become the keys
     * @param values the list that gives the value at each key position, read once
     * @return a new read-only map from each key to its value
     * @throws NullPointerException if {@code keys} or {@code values} is {@code null}
     * @throws DiwanCollectionsSizeMismatchException if the sizes differ
     */
    public static <T, V> EnumerableMap<T, V> combine(List<T> keys, List<? extends V> values) {
        Objects.requireNonNull(keys, "keys");
        Objects.requireNonNull(values, "values");
        if (values.size() != keys.size()) {
            throw new DiwanCollectionsSizeMismatchException(keys.size(), values.size());
        }
        List<T> keyCopy = ListReshaping.copyOf(keys);
        List<? extends V> valueCopy = ListReshaping.copyOf(values);
        if (valueCopy.size() != keyCopy.size()) {
            throw new DiwanCollectionsSizeMismatchException(keyCopy.size(), valueCopy.size());
        }
        LinkedHashMap<T, V> fresh = new LinkedHashMap<>((int) Math.ceil(keyCopy.size() / 0.75));
        for (int index = 0; index < keyCopy.size(); index++) {
            fresh.put(keyCopy.get(index), valueCopy.get(index));
        }
        return MapKeying.result(fresh);
    }

    /**
     * Collects the values of a sequence into working groups, in first-seen key order.
     *
     * @param source the sequence to read once
     * @param key the function that gives the group key of an element
     * @param value the function that gives the value stored for an element
     * @param <T> the element type
     * @param <K> the key type
     * @param <V> the value type
     * @return the working groups, for the caller to wrap and drop
     */
    private static <T, K, V> LinkedHashMap<K, ArrayList<V>> collect(Iterable<T> source,
            Function<? super T, ? extends K> key, Function<? super T, ? extends V> value) {
        LinkedHashMap<K, ArrayList<V>> working = new LinkedHashMap<>();
        for (T element : source) {
            K group = key.apply(element);
            MapKeying.addToGroup(working, group, value.apply(element));
        }
        return working;
    }
}
