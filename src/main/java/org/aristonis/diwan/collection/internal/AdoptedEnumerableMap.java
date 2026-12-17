// --- about start ---
// desc: The read-only view of a map the caller handed over, read without a copy.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import org.aristonis.diwan.collection.EnumerableMap;

import java.util.Map;

/**
 * The map returned by {@link EnumerableMap#adopt(Map)}: a read-only view that reads from the
 * map the caller handed over, without a copy. It is a different class from
 * {@code CopiedEnumerableMap} so that {@link EnumerableMap#of(Map)} copies its input, while
 * {@code adopt} does not.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public final class AdoptedEnumerableMap<K, V> extends ReadOnlyEnumerableMap<K, V> {

    /**
     * Creates a view that reads through to the map the caller handed over.
     *
     * @param entries the map to read through to, not copied
     * @throws NullPointerException if {@code entries} is {@code null}
     */
    public AdoptedEnumerableMap(Map<K, V> entries) {
        super(entries);
    }
}
