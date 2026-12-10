// --- about start ---
// desc: Writes a nested map or list by path into a copy and leaves the input unchanged.
// outline: Draft, newDraft, draftOf, put, nodeOf, rootOf, set, dataSet, forget, remove
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Writes a value at a dot path of a nested map or list. Only the nodes on the path are copied;
 * every other branch stays the caller's own object.
 */
final class PathWriting {

    /** Matches no segment, so every segment is a plain key. */
    static final Predicate<String> NO_WILDCARD = segment -> false;

    /** Matches the segment {@code "*"}, which stands for every entry of a node. */
    static final Predicate<String> WILDCARD = PathWalk.WILDCARD::equals;

    private PathWriting() {
    }

    /**
     * A node being written: its entries keyed by string, and whether it began as a list.
     */
    static final class Draft {

        /** The entries, in order; list indexes appear as the keys {@code "0"}, {@code "1"}. */
        final LinkedHashMap<Object, Object> entries;

        /** True when the draft was built from a list, so an emptied one stays a list. */
        final boolean listOrigin;

        /**
         * Creates a draft that takes ownership of the given entries.
         *
         * @param entries a fresh map the caller must not use again
         * @param listOrigin whether the draft stands for a list
         */
        Draft(LinkedHashMap<Object, Object> entries, boolean listOrigin) {
            this.entries = entries;
            this.listOrigin = listOrigin;
        }
    }

    /**
     * Creates an empty draft that stands for a map.
     *
     * @return a new empty draft
     */
    static Draft newDraft() {
        return new Draft(new LinkedHashMap<>(), false);
    }

    /**
     * Opens a node as a draft, copying it once.
     *
     * @param node a draft, a map, a list, or anything else
     * @return the draft itself, a copy of the map or list, or an empty draft for any other node
     */
    static Draft draftOf(Object node) {
        if (node instanceof Draft draft) {
            return draft;
        }
        if (node instanceof Map<?, ?> map) {
            return new Draft(new LinkedHashMap<Object, Object>(map), false);
        }
        if (node instanceof List<?> list) {
            return new Draft(PathWalk.indexKeyed(list), true);
        }
        return newDraft();
    }

    /**
     * Writes a value at a path inside a draft.
     *
     * @param node the draft to write into
     * @param segments the path segments, at least one
     * @param value the value to store
     * @param isWildcard tells which segments stand for every entry of a node
     */
    static void put(Draft node, List<String> segments, Object value,
            Predicate<String> isWildcard) {
        put(node, segments, 0, value, isWildcard);
    }

    private static void put(Draft node, List<String> segments, int position, Object value,
            Predicate<String> isWildcard) {
        String segment = segments.get(position);
        boolean isLast = position == segments.size() - 1;
        boolean isEvery = isWildcard.test(segment);
        if (isLast && isEvery) {
            for (Map.Entry<Object, Object> entry : node.entries.entrySet()) {
                entry.setValue(value);
            }
        } else if (isLast) {
            node.entries.put(segment, value);
        } else if (isEvery) {
            for (Map.Entry<Object, Object> entry : node.entries.entrySet()) {
                Draft child = draftOf(entry.getValue());
                entry.setValue(child);
                put(child, segments, position + 1, value, isWildcard);
            }
        } else {
            Draft child = draftOf(node.entries.get(segment));
            node.entries.put(segment, child);
            put(child, segments, position + 1, value, isWildcard);
        }
    }

    /**
     * Turns a finished draft into a node. A non-empty draft whose keys are exactly
     * {@code "0"} to {@code "n-1"} in order becomes a list, any other becomes a map, and an
     * emptied list stays a list.
     *
     * @param draft the draft to finish
     * @return an {@link EnumerableList} or an {@link EnumerableMap}
     */
    static Object nodeOf(Draft draft) {
        LinkedHashMap<Object, Object> finished = finishedEntries(draft);
        if (finished.isEmpty()) {
            return draft.listOrigin ? EnumerableList.empty() : EnumerableMap.empty();
        }
        if (isListShaped(finished)) {
            return CopiedEnumerableList.keeping(new ArrayList<>(finished.values()));
        }
        return MapKeying.result(finished);
    }

    /**
     * Turns a finished draft into the root map, whatever its shape.
     *
     * @param draft the draft to finish
     * @return the entries as a map
     */
    static EnumerableMap<String, Object> rootOf(Draft draft) {
        return typedKeys(finishedEntries(draft));
    }

    /**
     * Writes a value at a path of a copy of a map.
     *
     * @param root the map to copy, left unchanged
     * @param path the dot path
     * @param value the value to store
     * @return a new map with the value written
     */
    static EnumerableMap<String, Object> set(Map<String, ?> root, String path, Object value) {
        Draft draft = draftOf(root);
        put(draft, PathWalk.split(path), value, NO_WILDCARD);
        return rootOf(draft);
    }

    /**
     * Writes a value at a path of a copy of a root node, where the segment {@code "*"} stands for
     * every entry of the node it is applied to. The returned root follows the shape rule like
     * every written node: a list when its keys are exactly 0..n-1 in order, otherwise a map. An
     * empty root keeps the kind it had, and a {@code null} or scalar root becomes an empty map
     * before the write.
     *
     * @param root the map, list, or other node to copy, left unchanged
     * @param segments the path segments, at least one
     * @param value the value to store
     * @return an {@link EnumerableMap} or an {@link EnumerableList} with the value written
     */
    static Object dataSet(Object root, List<String> segments, Object value) {
        Draft draft = draftOf(root);
        put(draft, segments, value, WILDCARD);
        return nodeOf(draft);
    }

    /**
     * Removes the entry at a path of a copy of a map. The whole path is tried first as one key of
     * the map, then as a dot path. A path that leads nowhere, or through a {@code null} or a
     * scalar, removes nothing and gives back the input's content. Removing the only element of a
     * list leaves an empty list, removing the last of several leaves a shorter list, and removing
     * a middle element leaves a map keyed by the remaining indexes, which are not renumbered.
     *
     * @param root the map to copy, left unchanged
     * @param path the dot path, or a key that contains dots
     * @return a new map without the entry, or the input itself when it is already an
     *         {@link EnumerableMap} and the path leads nowhere
     */
    static EnumerableMap<String, Object> forget(Map<String, ?> root, String path) {
        if (PathWalk.step(root, path) != PathWalk.MISSING) {
            Draft whole = draftOf(root);
            whole.entries.remove(path);
            return rootOf(whole);
        }
        List<String> segments = PathWalk.split(path);
        if (PathWalk.walk(root, segments) == PathWalk.MISSING) {
            return EnumerableMap.of(root);
        }
        Draft draft = draftOf(root);
        remove(draft, segments, 0);
        return rootOf(draft);
    }

    private static void remove(Draft node, List<String> segments, int position) {
        String segment = segments.get(position);
        if (position == segments.size() - 1) {
            node.entries.remove(segment);
            return;
        }
        Draft child = draftOf(node.entries.get(segment));
        node.entries.put(segment, child);
        remove(child, segments, position + 1);
    }

    private static LinkedHashMap<Object, Object> finishedEntries(Draft draft) {
        LinkedHashMap<Object, Object> finished = new LinkedHashMap<>();
        for (Map.Entry<Object, Object> entry : draft.entries.entrySet()) {
            Object value = entry.getValue();
            finished.put(entry.getKey(), value instanceof Draft child ? nodeOf(child) : value);
        }
        return finished;
    }

    private static boolean isListShaped(Map<Object, Object> entries) {
        int i = 0;
        for (Object key : entries.keySet()) {
            if (!(key instanceof String text) || PathWalk.index(text) != i) {
                return false;
            }
            i++;
        }
        return true;
    }

    // The keys are Strings by construction: a map root has String keys and every written
    // segment is a String, so the cast cannot put a foreign key behind the type.
    @SuppressWarnings("unchecked")
    private static EnumerableMap<String, Object> typedKeys(LinkedHashMap<Object, Object> working) {
        return MapKeying.result((LinkedHashMap<String, Object>) (LinkedHashMap<?, ?>) working);
    }
}
