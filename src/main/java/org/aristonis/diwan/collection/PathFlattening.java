// --- about start ---
// desc: Turns a nested map into dot keys and dot keys back into a nested map.
// outline: dot, undot
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Flattens a nested map into dot keys and expands dot keys into a nested map. */
final class PathFlattening {

    private PathFlattening() {
    }

    /**
     * Flattens a nested map into one level of dot keys, in source iteration order.
     *
     * <p>A nested map or list with entries is flattened, and a list item takes its index as the key
     * segment. An empty nested map or list and every other value stay as a leaf, the same object. A
     * later entry with an equal flat key replaces the value and keeps the position of the first.
     * A map or list that contains itself recurses until {@link StackOverflowError}.
     *
     * @param root the map to flatten
     * @return a new read-only map from each dot key to its leaf value
     * @throws NullPointerException if a nested map holds a {@code null} key
     * @throws ClassCastException if a nested map holds a key that is not a {@link String}
     */
    static EnumerableMap<String, Object> dot(Map<String, ?> root) {
        LinkedHashMap<String, Object> flat = new LinkedHashMap<>();
        flatten("", root, flat);
        return MapKeying.result(flat);
    }

    /**
     * Expands dot keys into a nested map or list, in source iteration order.
     *
     * <p>Each key is split on every dot and written at that path, so a later key replaces what
     * an earlier key built on the same path. A value is stored as the same object, and a map or
     * list is copied only when a later key writes into it. The values are not walked, so a map
     * or list that contains itself is stored as it is.
     *
     * @param root the map of dot keys to expand
     * @return a new read-only map of the expanded nodes
     * @throws NullPointerException if a key is {@code null}
     */
    static EnumerableMap<String, Object> undot(Map<String, ?> root) {
        PathWriting.Draft draft = PathWriting.newDraft();
        for (Map.Entry<String, ?> entry : root.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "key");
            PathWriting.put(draft, PathWalk.split(key), entry.getValue(), PathWriting.NO_WILDCARD);
        }
        return PathWriting.rootOf(draft);
    }

    private static void flatten(String prefix, Object node, LinkedHashMap<String, Object> flat) {
        for (Map.Entry<?, ?> entry : PathWalk.entriesOf(node).entrySet()) {
            if (entry.getKey() == null) {
                throw new NullPointerException("key");
            }
            String key = (String) entry.getKey();
            Object value = entry.getValue();
            if (isNonEmptyContainer(value)) {
                flatten(prefix + key + PathWalk.SEPARATOR, value, flat);
            } else {
                flat.put(prefix + key, value);
            }
        }
    }

    private static boolean isNonEmptyContainer(Object value) {
        if (value instanceof Map<?, ?> map) {
            return !map.isEmpty();
        }
        return value instanceof List<?> list && !list.isEmpty();
    }
}
