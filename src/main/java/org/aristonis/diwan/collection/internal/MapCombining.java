// --- about start ---
// desc: Combines a map with another map.
// outline: mergeWith, union
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.aristonis.diwan.collection.EnumerableMap;

/**
 * Holds the loops that combine a map with another map, for {@code EnumerableMap.mergeWith}
 * and {@code EnumerableMap.union}.
 * The class has no state and is never instantiated.
 */
public final class MapCombining {

    private MapCombining() {
    }

    /**
     * Builds a map of the source entries with every entry of another map put on top.
     *
     * @param source the map whose keys come first, in its order
     * @param other the map whose values win on a shared key, read once
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map; the other map's new keys follow in its order
     * @throws NullPointerException if {@code source} or {@code other} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> mergeWith(Map<K, V> source,
            Map<? extends K, ? extends V> other) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(other, "other");
        LinkedHashMap<K, V> fresh = new LinkedHashMap<>(source);
        fresh.putAll(other);
        return MapKeying.result(fresh);
    }

    /**
     * Builds a map of the source entries with the entries of another map added for the keys the
     * source lacks.
     *
     * @param source the map whose keys and values all stay, in its order
     * @param other the map whose entries are added for new keys only, read once
     * @param <K> the key type
     * @param <V> the value type
     * @return a new read-only map; the other map's new keys follow in its order
     * @throws NullPointerException if {@code source} or {@code other} is {@code null}
     */
    public static <K, V> EnumerableMap<K, V> union(Map<K, V> source,
            Map<? extends K, ? extends V> other) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(other, "other");
        LinkedHashMap<K, V> fresh = new LinkedHashMap<>(source);
        for (Map.Entry<? extends K, ? extends V> entry : other.entrySet()) {
            // containsKey, not putIfAbsent: putIfAbsent overwrites a stored null.
            if (!fresh.containsKey(entry.getKey())) {
                fresh.put(entry.getKey(), entry.getValue());
            }
        }
        return MapKeying.result(fresh);
    }
}
