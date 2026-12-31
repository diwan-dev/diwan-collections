// --- about start ---
// desc: Copies every map and list of a nested tree. The walk uses an explicit stack, so depth is
//   limited by memory, and keeps shared nodes and loops.
// outline: copy, copyOf, fill, Pending
// --- about end ---
package org.aristonis.diwan.collection.path;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.internal.Covers;

/** Copies a tree of maps and lists into new {@link LinkedHashMap}s and {@link ArrayList}s. */
final class TreeCopying {

    private TreeCopying() {
    }

    /** A source node and its still empty copy. */
    private static final class Pending {
        private final Object source;
        private final Object copy;

        Pending(Object source, Object copy) {
            this.source = source;
            this.copy = copy;
        }
    }

    /**
     * Copies a map or list and every map and list below it.
     *
     * <p>No method of a node or a leaf is called to compare or print it. Keys are put into the
     * new maps and are otherwise left alone.
     *
     * @param root the map or list to copy
     * @return the copy, a {@link LinkedHashMap} or an {@link ArrayList}
     */
    static Object copy(Object root) {
        // Keyed by identity: one source node has one copy, which also closes a loop.
        Map<Object, Object> copies = new IdentityHashMap<>();
        Deque<Pending> pending = new ArrayDeque<>();
        Object result = copyOf(root, copies, pending);
        while (!pending.isEmpty()) {
            fill(pending.pop(), copies, pending);
        }
        return result;
    }

    private static Object copyOf(Object value, Map<Object, Object> copies,
            Deque<Pending> pending) {
        // A cover is new on every read, so only the node under it identifies a shared node.
        Object node = Covers.unwrap(value);
        if (!(node instanceof Map) && !(node instanceof List)) {
            return value;
        }
        Object copy = copies.get(node);
        if (copy == null) {
            copy = node instanceof Map ? new LinkedHashMap<>() : new ArrayList<>();
            copies.put(node, copy);
            pending.push(new Pending(node, copy));
        }
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static void fill(Pending next, Map<Object, Object> copies, Deque<Pending> pending) {
        if (next.source instanceof Map<?, ?> map) {
            Map<Object, Object> target = (Map<Object, Object>) next.copy;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                target.put(entry.getKey(), copyOf(entry.getValue(), copies, pending));
            }
            return;
        }
        List<Object> target = (List<Object>) next.copy;
        for (Object item : (List<?>) next.source) {
            target.add(copyOf(item, copies, pending));
        }
    }
}
