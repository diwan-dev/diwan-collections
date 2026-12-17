// --- about start ---
// desc: The library's own read-only map: the copy that EnumerableMap.of returns and the
//   result of an operation that keeps entries.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import org.aristonis.diwan.collection.EnumerableMap;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The library's own read-only map: the copy that {@link EnumerableMap#of(Map)} returns and the
 * result of every operation.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public final class CopiedEnumerableMap<K, V> extends ReadOnlyEnumerableMap<K, V> {

    private CopiedEnumerableMap(LinkedHashMap<K, V> storage) {
        super(storage);
    }

    /**
     * Copies the given entries, keeping their iteration order.
     *
     * @param source the entries to copy
     * @param <K> the key type
     * @param <V> the value type
     * @return a map that holds a copy of {@code source}
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public static <K, V> CopiedEnumerableMap<K, V> copying(Map<? extends K, ? extends V> source) {
        return new CopiedEnumerableMap<>(
                new LinkedHashMap<K, V>(Objects.requireNonNull(source, "entries")));
    }

    /**
     * Wraps a fresh map the library just built, without a copy.
     *
     * @param fresh the working map; the caller must not use it again
     * @param <K> the key type
     * @param <V> the value type
     * @return a map that reads from {@code fresh}
     * @throws NullPointerException if {@code fresh} is {@code null}
     */
    public static <K, V> CopiedEnumerableMap<K, V> keeping(LinkedHashMap<K, V> fresh) {
        return new CopiedEnumerableMap<>(fresh);
    }
}
