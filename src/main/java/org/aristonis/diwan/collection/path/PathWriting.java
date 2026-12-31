// --- about start ---
// desc: Writes a nested map or list by path into a copy, keeps the type of every caller node,
//     fails when a path meets a value it cannot write into, and leaves the input unchanged.
// outline: Origin, Draft, newMapDraft, draftOf, rootDraft, put, putEvery, nodeOf, rootOf, set,
//     dataSet, dataFill, unchanged, forget, remove, removeEntry
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathMalformedException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathSetConflictException;
import org.aristonis.diwan.collection.internal.MapKeying;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Writes a value at a dot path of a nested map or list. Only the nodes on the path are copied;
 * every other branch stays the caller's own object.
 *
 * <p>A node the caller gave keeps its type: a map stays a map and a list stays a list. A node the
 * write creates for a missing entry is finished by the list rule: it is a list when its keys are
 * exactly {@code "0"} to {@code "n-1"} in order and {@code n} is at least 1, otherwise a map. A
 * value that is neither a map nor a list in the way of a write is never replaced: the write
 * fails with {@code PATH_SET_CONFLICT}, as does an index beyond the end of a list or a segment
 * that is not an index on a list.
 */
final class PathWriting {

    /** Matches no segment, so every segment is a plain key. */
    static final Predicate<String> NO_WILDCARD = segment -> false;

    /** Matches the segment {@code "*"}, which stands for every entry of a node. */
    static final Predicate<String> WILDCARD = PathGrammar.WILDCARD::equals;

    private PathWriting() {
    }

    /** Where a draft came from, which decides the type its finished node has. */
    enum Origin {
        /** A map of the caller, or a root that starts as a map. */
        MAP,
        /** A list of the caller. */
        LIST,
        /** A node the write created for a missing entry. */
        CREATED
    }

    /**
     * A node being written: its entries keyed by string and where it came from.
     */
    static final class Draft {

        /** The entries, in order; list indexes appear as the keys {@code "0"}, {@code "1"}. */
        final LinkedHashMap<Object, Object> entries;

        /** Where the draft came from. */
        final Origin origin;

        /** The caller's node the draft was copied from, or {@code null} for a created one. */
        final Object source;

        /**
         * Creates a draft that takes ownership of the given entries.
         *
         * @param entries a fresh map the caller must not use again
         * @param origin where the draft came from
         * @param source the caller's node it was copied from, or {@code null}
         */
        Draft(LinkedHashMap<Object, Object> entries, Origin origin, Object source) {
            this.entries = entries;
            this.origin = origin;
            this.source = source;
        }
    }

    /**
     * Creates an empty draft that stands for a map.
     *
     * @return a new empty map draft
     */
    static Draft newMapDraft() {
        return new Draft(new LinkedHashMap<>(), Origin.MAP, null);
    }

    /**
     * Opens a container as a draft, copying it once.
     *
     * @param node a draft, a map, or a list; every caller has checked this, so any other
     *         node is a programming error of the library
     * @return the draft itself, or a copy of the map or list
     */
    static Draft draftOf(Object node) {
        if (node instanceof Draft draft) {
            return draft;
        }
        if (node instanceof Map<?, ?> map) {
            return new Draft(new LinkedHashMap<Object, Object>(map), Origin.MAP, map);
        }
        List<?> list = (List<?>) node;
        return new Draft(PathWalk.indexKeyed(list), Origin.LIST, list);
    }

    /**
     * Writes a value at a path inside a draft.
     *
     * @param node the draft to write into
     * @param segments the path segments, at least one
     * @param value the value to store
     * @param isWildcard tells which segments stand for every entry of a node
     * @param member the name of the operation, reported when the write fails
     * @throws DiwanCollectionsPathSetConflictException when a segment meets a value it cannot
     *     write into
     */
    static void put(Draft node, List<String> segments, Object value,
            Predicate<String> isWildcard, String member) {
        put(node, segments, 0, value, isWildcard, member, true);
    }

    private static void put(Draft node, List<String> segments, int position, Object value,
            Predicate<String> isWildcard, String member, boolean overwrite) {
        String segment = segments.get(position);
        boolean isLast = position == segments.size() - 1;
        if (isWildcard.test(segment)) {
            putEvery(node, segments, position, value, isWildcard, member, overwrite);
            return;
        }
        String key = keyOf(node, segment, position, member);
        if (isLast) {
            if (overwrite || !node.entries.containsKey(key)) {
                node.entries.put(key, value);
            }
            return;
        }
        if (!overwrite && isChildFilled(node, key, segments, position + 1)) {
            return;
        }
        Draft child = childDraft(node, key, position + 1, member);
        put(child, segments, position + 1, value, isWildcard, member, overwrite);
    }

    private static void putEvery(Draft node, List<String> segments, int position, Object value,
            Predicate<String> isWildcard, String member, boolean overwrite) {
        boolean isLast = position == segments.size() - 1;
        for (Map.Entry<Object, Object> entry : node.entries.entrySet()) {
            if (isLast) {
                if (overwrite) {
                    entry.setValue(value);
                }
                continue;
            }
            if (!overwrite && PathWalk.isFilled(entry.getValue(), segments, position + 1)) {
                continue;
            }
            Draft child = containerDraft(entry.getValue(), position + 1, member);
            entry.setValue(child);
            put(child, segments, position + 1, value, isWildcard, member, overwrite);
        }
    }

    private static boolean isChildFilled(Draft node, String key, List<String> segments,
            int position) {
        return node.entries.containsKey(key)
                && PathWalk.isFilled(node.entries.get(key), segments, position);
    }

    private static String keyOf(Draft node, String segment, int position, String member) {
        if (node.origin != Origin.LIST) {
            return segment;
        }
        int index = PathGrammar.index(segment);
        if (index < 0 || index > node.entries.size()) {
            throw new DiwanCollectionsPathSetConflictException(
                    member, position, typeName(node.source));
        }
        return segment;
    }

    private static Draft childDraft(Draft node, String key, int position, String member) {
        Draft child = node.entries.containsKey(key)
                ? containerDraft(node.entries.get(key), position, member)
                : new Draft(new LinkedHashMap<>(), Origin.CREATED, null);
        node.entries.put(key, child);
        return child;
    }

    private static String typeName(Object value) {
        return value == null ? "null" : value.getClass().getName();
    }

    private static Draft containerDraft(Object element, int position, String member) {
        if (element instanceof Draft || element instanceof Map || element instanceof List) {
            return draftOf(element);
        }
        throw new DiwanCollectionsPathSetConflictException(member, position, typeName(element));
    }

    /**
     * Turns a finished draft into a node. A map draft becomes a map and a list draft becomes a
     * list. A created draft becomes a list when its keys are exactly {@code "0"} to
     * {@code "n-1"} in order and {@code n} is at least 1, otherwise a map.
     *
     * @param draft the draft to finish
     * @return an {@link EnumerableList} or an {@link EnumerableMap}
     */
    static Object nodeOf(Draft draft) {
        LinkedHashMap<Object, Object> finished = finishedEntries(draft);
        boolean isList = draft.origin == Origin.LIST
                || draft.origin == Origin.CREATED && !finished.isEmpty() && isListShaped(finished);
        if (isList) {
            return finished.isEmpty()
                    ? EnumerableList.empty()
                    : ListBridge.keeping(new ArrayList<>(finished.values()));
        }
        return finished.isEmpty() ? EnumerableMap.empty() : MapKeying.result(finished);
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
     * @throws DiwanCollectionsPathMalformedException for a malformed path, or
     *     DiwanCollectionsPathSetConflictException when the
     *         path meets a value it cannot write into
     */
    static EnumerableMap<String, Object> set(Map<String, ?> root, String path, Object value) {
        List<String> segments = PathGrammar.split(path, PathGrammar.MEMBER_SET);
        Draft draft = draftOf(root);
        put(draft, segments, value, NO_WILDCARD, PathGrammar.MEMBER_SET);
        return rootOf(draft);
    }

    /**
     * Writes a value at a path of a copy of a root node, where the segment {@code "*"} stands for
     * every entry of the node it is applied to. A {@code null} root starts as an empty map, a map
     * root stays a map and a list root stays a list.
     *
     * @param root the map or list to copy, left unchanged, or {@code null}
     * @param segments the path segments, at least one
     * @param value the value to store
     * @return an {@link EnumerableMap} or an {@link EnumerableList} with the value written
     * @throws DiwanCollectionsPathSetConflictException when the root is a scalar or the path meets
     *     a value it
     *         cannot write into
     */
    static Object dataSet(Object root, List<String> segments, Object value) {
        Draft draft = rootDraft(root, PathGrammar.MEMBER_DATA_SET);
        put(draft, segments, value, WILDCARD, PathGrammar.MEMBER_DATA_SET);
        return nodeOf(draft);
    }

    /**
     * Writes a value at a path of a copy of a root node only where the last segment is missing,
     * where the segment {@code "*"} stands for every entry of the node it is applied to. An entry
     * counts as present when its node contains the key, so a stored {@code null} is kept. The
     * path is read once first: when nothing is missing no draft is opened and the root comes back
     * by the no-op rule, and a branch that needs no write is never copied. A {@code null} root
     * whose first segment is {@code "*"} gives {@code null}.
     *
     * @param root the map or list to copy, left unchanged, or {@code null}
     * @param segments the path segments, at least one
     * @param value the value to store where the last segment is missing
     * @return an {@link EnumerableMap} or an {@link EnumerableList} with the value written, the
     *     root itself or a read-only copy of it when nothing is missing, or {@code null}
     * @throws DiwanCollectionsPathSetConflictException when the root is a scalar or the path
     *     meets a value it cannot write into
     */
    static Object dataFill(Object root, List<String> segments, Object value) {
        if (root == null && PathGrammar.WILDCARD.equals(segments.get(0))) {
            return null;
        }
        if (PathWalk.isFilled(root, segments, 0)) {
            return unchanged(root);
        }
        Draft draft = rootDraft(root, PathGrammar.MEMBER_DATA_FILL);
        put(draft, segments, 0, value, WILDCARD, PathGrammar.MEMBER_DATA_FILL, false);
        return nodeOf(draft);
    }

    /**
     * Gives the result of a write that changed nothing: a library node comes back as itself and
     * a plain map or list as a read-only copy.
     *
     * @param root the node the write started from, a map or a list
     * @return the same {@link EnumerableMap} or {@link EnumerableList}, or a read-only copy; a
     *     scalar root is returned as it is
     */
    static Object unchanged(Object root) {
        if (root instanceof Map<?, ?> map) {
            return EnumerableMap.of(map);
        }
        if (root instanceof List<?> list) {
            return EnumerableList.of(list);
        }
        return root;
    }

    /**
     * Opens the root of a data write: a {@code null} root starts as an empty map, a map or a
     * list is copied once and a scalar is refused.
     *
     * @param root the map or list to open, or {@code null}
     * @param member the name of the operation, reported when the root is refused
     * @return the draft of the root
     * @throws DiwanCollectionsPathSetConflictException when the root is a scalar
     */
    private static Draft rootDraft(Object root, String member) {
        if (root == null) {
            return newMapDraft();
        }
        if (PathWalk.isContainer(root)) {
            return draftOf(root);
        }
        throw new DiwanCollectionsPathSetConflictException(member, 0, typeName(root));
    }

    /**
     * Removes the entry at a path of a copy of a map. A path that leads nowhere, or through a
     * {@code null} or a scalar, removes nothing and gives back the input's content. Removing an
     * element of a list shifts the later elements down, so the list stays a list.
     *
     * @param root the map to copy, left unchanged
     * @param path the dot path
     * @return a new map without the entry, or the input's content when the path leads nowhere
     * @throws DiwanCollectionsPathMalformedException for a malformed path
     */
    static EnumerableMap<String, Object> forget(Map<String, ?> root, String path) {
        List<String> segments = PathGrammar.split(path, PathGrammar.MEMBER_FORGET);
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
            removeEntry(node, segment);
            return;
        }
        Draft child = draftOf(node.entries.get(segment));
        node.entries.put(segment, child);
        remove(child, segments, position + 1);
    }

    /**
     * Removes one entry of a draft; on a list draft the later indexes move down by one.
     *
     * @param node the draft to change
     * @param segment the key, or the canonical index for a list draft
     */
    static void removeEntry(Draft node, String segment) {
        node.entries.remove(segment);
        if (node.origin != Origin.LIST) {
            return;
        }
        List<Object> values = new ArrayList<>(node.entries.values());
        node.entries.clear();
        for (int i = 0; i < values.size(); i++) {
            node.entries.put(Integer.toString(i), values.get(i));
        }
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
            if (!(key instanceof String text) || PathGrammar.index(text) != i) {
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
