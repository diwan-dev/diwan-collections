// --- about start ---
// desc: The keyed operations behind EnumerableMap and the shared pair, group and count loops
//   that the list side uses too.
// outline: result; sortKeys by direction or comparator; one shared stable key sort; other keyed
//   operations.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.SortDirection;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullSortKeyException;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Holds the keyed operations behind {@link EnumerableMap} and the loops the list side shares
 * with it. The class has no state and is never instantiated.
 */
public final class MapKeying {

    private MapKeying() {
    }

    /**
     * Wraps a freshly built map as the read-only result every keyed operation returns.
     *
     * @param fresh the working map; the caller must not use it again
     * @param <K> the key type
     * @param <V> the value type
     * @return a map that reads from {@code fresh}
     * @throws NullPointerException if {@code fresh} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> result(LinkedHashMap<K, V> fresh) {
        return CopiedEnumerableMap.keeping(fresh);
    }

    /**
     * Builds the read-only map that turns each value of the source into a key.
     *
     * @param source the map to flip; its values become keys
     * @param <K> the key type of the source, which becomes the value type of the result
     * @param <V> the value type of the source, which becomes the key type of the result
     * @return a new read-only map of the flipped entries
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <K, V> EnumerableMap<V, K> flip(Map<K, V> source) {
        Objects.requireNonNull(source, "source");
        LinkedHashMap<V, K> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            fresh.put(entry.getValue(), entry.getKey());
        }
        return result(fresh);
    }

    /**
     * Builds the read-only map of the source entries ordered by key.
     *
     * <p>The sort is stable, so keys that compare equal keep source order in both directions.
     * Keys that cannot be compared with each other throw {@link ClassCastException}; a map of
     * one key never compares.
     *
     * @param source the map to order
     * @param direction the sort direction
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of the same entries ordered by key
     * @throws NullPointerException if {@code source} or {@code direction} is {@code null}
     * @throws DiwanCollectionsNullSortKeyException if a key is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> sortKeys(Map<K, V> source, SortDirection direction) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(direction, "direction");
        List<Map.Entry<K, V>> entries = snapshot(source);
        int position = 0;
        for (Map.Entry<K, V> entry : entries) {
            if (entry.getKey() == null) {
                throw new DiwanCollectionsNullSortKeyException("sortKeys", position);
            }
            position++;
        }
        return sortedByKey(entries, naturalKeyOrder(direction));
    }

    /**
     * Builds the read-only map of the source entries ordered by a comparator on the keys.
     *
     * <p>The sort is stable, so keys the comparator ties keep source order. The comparator
     * decides how a {@code null} key sorts; a failure it throws propagates as it is.
     *
     * @param source the map to order
     * @param order the comparator that gives the key order
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of the same entries in the comparator's key order
     * @throws NullPointerException if {@code source} or {@code order} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> sortKeys(
            Map<K, V> source, Comparator<? super K> order) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(order, "order");
        return sortedByKey(snapshot(source), order);
    }

    private static <K, V> List<Map.Entry<K, V>> snapshot(Map<K, V> source) {
        List<Map.Entry<K, V>> entries = new ArrayList<>(source.size());
        for (Map.Entry<K, V> entry : source.entrySet()) {
            entries.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
        }
        return entries;
    }

    private static <K, V> EnumerableMap<K, V> sortedByKey(
            List<Map.Entry<K, V>> entries, Comparator<? super K> order) {
        entries.sort((left, right) -> order.compare(left.getKey(), right.getKey()));
        LinkedHashMap<K, V> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : entries) {
            fresh.put(entry.getKey(), entry.getValue());
        }
        return result(fresh);
    }

    /**
     * Builds the read-only map of the source entries whose keys are listed.
     *
     * <p>The entries keep source order, and listed keys that the source does not hold are
     * ignored. The key iterable is read once.
     *
     * @param source the map to filter
     * @param keys the keys to keep; {@code null} keys are matched as ordinary keys
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of the kept entries
     * @throws NullPointerException if {@code source} or {@code keys} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> only(Map<K, V> source, Iterable<? extends K> keys) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(keys, "keys");
        HashSet<Object> listed = listedKeys(keys);
        return select(source, (key, value) -> listed.contains(key));
    }

    /**
     * Builds the read-only map of the source entries whose keys are not listed.
     *
     * <p>The entries keep source order, and listed keys that the source does not hold are
     * ignored. The key iterable is read once.
     *
     * @param source the map to filter
     * @param keys the keys to drop; {@code null} keys are matched as ordinary keys
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of the remaining entries
     * @throws NullPointerException if {@code source} or {@code keys} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> except(Map<K, V> source, Iterable<? extends K> keys) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(keys, "keys");
        HashSet<Object> listed = listedKeys(keys);
        return select(source, (key, value) -> !listed.contains(key));
    }

    /**
     * Builds the read-only map of the source entries the test accepts.
     *
     * <p>The test runs once per entry, in source order, with the key first and the value
     * second. The kept entries hold the same value objects as the source.
     *
     * @param source the map to filter
     * @param test the condition on a key and its value
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map of the kept entries
     * @throws NullPointerException if {@code source} or {@code test} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> filter(
            Map<K, V> source, BiPredicate<? super K, ? super V> test) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(test, "test");
        return select(source, test);
    }

    /**
     * Builds the read-only map of the pairs the mapper returns for each source entry.
     *
     * @param source the map to read
     * @param mapper the function from a key and its value to the pairs to add
     * @param <K> the key type of the source
     * @param <V> the value type of the source
     * @param <K2> the key type of the result
     * @param <V2> the value type of the result
     * @return a new read-only map of the collected pairs
     * @throws NullPointerException if {@code source} or {@code mapper} is {@code null}
     * @throws DiwanCollectionsNullCallbackResultException if the mapper
     *     returns {@code null}
     */
    public static <K, V, K2, V2> EnumerableMap<K2, V2> mapWithKeys(Map<K, V> source,
            BiFunction<? super K, ? super V, ? extends Map<? extends K2, ? extends V2>> mapper) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(mapper, "mapper");
        LinkedHashMap<K2, V2> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            writePairs(fresh, mapper.apply(entry.getKey(), entry.getValue()));
        }
        return result(fresh);
    }

    /**
     * Builds the read-only map keyed by the key the function computes for each source entry.
     *
     * <p>A later equal key replaces the value and keeps the position of the first.
     *
     * @param source the map to read
     * @param key the function from a key and its value to the new key
     * @param <K> the key type of the source
     * @param <V> the value type of the source
     * @param <K2> the key type of the result
     * @return a new read-only map of the values under their new keys
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     */
    public static <K, V, K2> EnumerableMap<K2, V> keyBy(Map<K, V> source,
            BiFunction<? super K, ? super V, ? extends K2> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K2, V> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            fresh.put(key.apply(entry.getKey(), entry.getValue()), entry.getValue());
        }
        return result(fresh);
    }

    /**
     * Adds one to the count of the key in the working map, starting at one for a new key.
     *
     * @param counts the working map of counts; a new key is appended after the existing ones
     * @param key the key to count, which may be {@code null}
     * @param <K> the key type of the working map
     */
    static <K> void tally(LinkedHashMap<K, Long> counts, K key) {
        counts.merge(key, 1L, Long::sum);
    }

    /**
     * Builds the read-only map of how many entries the function computes for each key.
     *
     * <p>The function runs once per entry, in order, with the key first and the value second.
     * Keys keep the order in which they are first seen, and a {@code null} key is counted.
     *
     * @param source the map to read
     * @param key the function from a key and its value to the key to count
     * @param <K> the key type of the source
     * @param <V> the value type of the source
     * @param <K2> the key type of the result
     * @return a new read-only map from each computed key to its count
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     */
    public static <K, V, K2> EnumerableMap<K2, Long> countBy(Map<K, V> source,
            BiFunction<? super K, ? super V, ? extends K2> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K2, Long> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            tally(fresh, key.apply(entry.getKey(), entry.getValue()));
        }
        return result(fresh);
    }

    /**
     * Builds the read-only map from each computed key to the read-only list of its values.
     *
     * <p>Keys keep the order in which they are first seen, and the values of a group keep source
     * order. A {@code null} key is an ordinary key.
     *
     * @param source the map to group
     * @param key the function from a key and its value to the group key
     * @param <K> the key type of the source
     * @param <V> the value type of the source
     * @param <K2> the key type of the result
     * @return a new read-only map from each computed key to its group
     * @throws NullPointerException if {@code source} or {@code key} is {@code null}
     */
    public static <K, V, K2> EnumerableMap<K2, EnumerableList<V>> groupBy(Map<K, V> source,
            BiFunction<? super K, ? super V, ? extends K2> key) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(key, "key");
        LinkedHashMap<K2, ArrayList<V>> working = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            addToGroup(working, key.apply(entry.getKey(), entry.getValue()), entry.getValue());
        }
        return groupsOf(working, null);
    }

    /**
     * Adds an element to its group, opening the group in first-seen key order.
     *
     * @param working the groups built so far, in first-seen key order
     * @param group the group key of the element, possibly {@code null}
     * @param element the element to add
     * @param <K> the group key type
     * @param <T> the element type
     */
    static <K, T> void addToGroup(LinkedHashMap<K, ArrayList<T>> working, K group, T element) {
        ArrayList<T> members = working.get(group);
        if (members == null) {
            members = new ArrayList<>();
            working.put(group, members);
        }
        members.add(element);
    }

    /**
     * Turns the working groups into the read-only map every grouping operation returns.
     *
     * <p>Each group becomes a read-only list in key order. With a hook source, the group goes
     * through that list's {@code newList} hook once per group; without one, it becomes a plain
     * read-only list. A hook that throws leaves no partial result.
     *
     * @param working the groups in first-seen key order; the caller must not use them again
     * @param hookSource the list whose {@code newList} hook builds each group, or {@code null}
     *     for plain lists
     * @param <K> the key type
     * @param <T> the element type
     * @return a new read-only map from each key to its group
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList}
     *     returns {@code null}
     */
    static <K, T> EnumerableMap<K, EnumerableList<T>> groupsOf(
            LinkedHashMap<K, ArrayList<T>> working, List<T> hookSource) {
        LinkedHashMap<K, EnumerableList<T>> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, ArrayList<T>> entry : working.entrySet()) {
            fresh.put(entry.getKey(), hookSource == null
                    ? ListBridge.keeping(entry.getValue())
                    : ListResults.keep(hookSource, entry.getValue(), "groupBy"));
        }
        return result(fresh);
    }

    /**
     * Writes the pairs a mapper returned into the working map, in the order the pairs iterate.
     *
     * <p>A later equal key replaces the value and keeps its first position.
     *
     * @param into the working map that receives the pairs
     * @param pairs the pairs the mapper returned
     * @param <K2> the key type of the working map
     * @param <V2> the value type of the working map
     * @throws DiwanCollectionsNullCallbackResultException if {@code pairs} is
     *     {@code null}
     */
    static <K2, V2> void writePairs(LinkedHashMap<K2, V2> into,
            Map<? extends K2, ? extends V2> pairs) {
        if (pairs == null) {
            throw new DiwanCollectionsNullCallbackResultException("mapWithKeys", "mapper");
        }
        for (Map.Entry<? extends K2, ? extends V2> entry : pairs.entrySet()) {
            into.put(entry.getKey(), entry.getValue());
        }
    }

    private static HashSet<Object> listedKeys(Iterable<?> keys) {
        HashSet<Object> listed = new HashSet<>();
        for (Object key : keys) {
            listed.add(key);
        }
        return listed;
    }

    private static <K, V> EnumerableMap<K, V> select(
            Map<K, V> source, BiPredicate<? super K, ? super V> keep) {
        LinkedHashMap<K, V> fresh = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : source.entrySet()) {
            K key = entry.getKey();
            V value = entry.getValue();
            if (keep.test(key, value)) {
                fresh.put(key, value);
            }
        }
        return result(fresh);
    }

    // K cannot carry a Comparable bound on an interface member, so natural order is by cast.
    @SuppressWarnings("unchecked")
    private static <K> Comparator<K> naturalKeyOrder(SortDirection direction) {
        Comparator<Comparable<Object>> order = ListSorting.<Comparable<Object>>keyOrder(direction);
        return (Comparator<K>) (Comparator<?>) order;
    }
}
