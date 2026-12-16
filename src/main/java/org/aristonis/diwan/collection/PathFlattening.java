// --- about start ---
// desc: Turns a nested map into dot keys and dot keys back into a nested map. The flattening
//     walks with an explicit stack, so depth is limited by memory and a cycle is reported.
// outline: dot, undot, Frame, isNonEmptyContainer
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Flattens a nested map into dot keys and expands dot keys into a nested map. */
final class PathFlattening {

    private PathFlattening() {
    }

    /** One node being flattened: its entries, its depth and the length of its key prefix. */
    private static final class Frame {
        private final Object node;
        private final Iterator<? extends Map.Entry<?, ?>> entries;
        private final int depth;
        private final int prefixLength;

        Frame(Object node, Iterator<? extends Map.Entry<?, ?>> entries, int depth,
                int prefixLength) {
            this.node = node;
            this.entries = entries;
            this.depth = depth;
            this.prefixLength = prefixLength;
        }
    }

    /**
     * Flattens a nested map into one level of dot keys, in source iteration order.
     *
     * <p>A nested map or list with entries is flattened, and a list item takes its index as the
     * key segment. An empty nested map or list and every other value stay as a leaf, the same
     * object.
     * The walk uses an explicit stack, so a deeply nested map does not overflow the call stack. A
     * node reached by two branches without a cycle is flattened under both.
     *
     * @param root the map to flatten
     * @return a new read-only map from each dot key to its leaf value
     * @throws NullPointerException if a nested map holds a {@code null} key
     * @throws ClassCastException if a nested map holds a key that is not a {@link String}
     * @throws DiwanCollectionsException with code {@code PATH_KEY_NOT_SEGMENT} when a key is empty
     *     or holds a dot, and with code {@code PATH_CYCLE} when a map or list holds itself
     */
    static EnumerableMap<String, Object> dot(Map<String, ?> root) {
        LinkedHashMap<String, Object> flat = new LinkedHashMap<>();
        StringBuilder key = new StringBuilder();
        Set<Object> onBranch = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Frame> stack = new ArrayDeque<>();
        push(stack, onBranch, root, 0, 0);
        while (!stack.isEmpty()) {
            Frame frame = stack.peek();
            if (!frame.entries.hasNext()) {
                stack.pop();
                onBranch.remove(frame.node);
                continue;
            }
            Map.Entry<?, ?> entry = frame.entries.next();
            String segment = segmentOf(entry, frame.depth);
            key.setLength(frame.prefixLength);
            key.append(segment);
            Object value = entry.getValue();
            if (!isNonEmptyContainer(value)) {
                flat.put(key.toString(), value);
                continue;
            }
            if (onBranch.contains(value)) {
                throw CollectionErrors.pathCycle(PathGrammar.MEMBER_DOT, frame.depth);
            }
            key.append(PathGrammar.SEPARATOR);
            push(stack, onBranch, value, frame.depth + 1, key.length());
        }
        return MapKeying.result(flat);
    }

    /**
     * Expands dot keys into a nested map or list, in source iteration order.
     *
     * <p>Each key is split on every dot and written at that path. A later key that goes through a
     * scalar or a stored {@code null} an earlier key wrote throws {@code PATH_SET_CONFLICT}, and a
     * later key replaces a value an earlier key wrote at the same path. A value is stored as the
     * same object. A Map or List an earlier key stored is copied and written into, so the
     * caller's map or list is never changed. The values are not walked, so a map or list that
     * contains itself is stored as it is.
     *
     * @param root the map of dot keys to expand
     * @return a new read-only map of the expanded nodes
     * @throws NullPointerException if a key is {@code null}
     * @throws DiwanCollectionsException with code {@code PATH_MALFORMED} when a key is empty or
     *     has an empty segment, and with code {@code PATH_SET_CONFLICT} when a key goes through a
     *     value an earlier key wrote
     */
    static EnumerableMap<String, Object> undot(Map<String, ?> root) {
        PathWriting.Draft draft = PathWriting.newMapDraft();
        for (Map.Entry<String, ?> entry : root.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "key");
            PathWriting.put(draft, PathGrammar.split(key, PathGrammar.MEMBER_UNDOT),
                    entry.getValue(), PathWriting.NO_WILDCARD, PathGrammar.MEMBER_UNDOT);
        }
        return PathWriting.rootOf(draft);
    }

    private static void push(Deque<Frame> stack, Set<Object> onBranch, Object node, int depth,
            int prefixLength) {
        onBranch.add(node);
        stack.push(new Frame(
                node, PathWalk.entriesOf(node).entrySet().iterator(), depth, prefixLength));
    }

    private static String segmentOf(Map.Entry<?, ?> entry, int depth) {
        if (entry.getKey() == null) {
            throw new NullPointerException("key");
        }
        String segment = (String) entry.getKey();
        if (segment.isEmpty() || segment.indexOf(PathGrammar.SEPARATOR) >= 0) {
            throw CollectionErrors.pathKeyNotSegment(PathGrammar.MEMBER_DOT, depth);
        }
        return segment;
    }

    private static boolean isNonEmptyContainer(Object value) {
        if (value instanceof Map<?, ?> map) {
            return !map.isEmpty();
        }
        return value instanceof List<?> list && !list.isEmpty();
    }
}
