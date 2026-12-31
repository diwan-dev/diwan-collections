// --- about start ---
// desc: Nested maps and lists, a deep read-only copy, a counting map and probes that the
//   path tests share.
// outline: map, list, frozen, deepCopyOf, CountingMap, Exploding, Plain, assertReadOnly,
//   assertFullyReadOnly
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.function.Executable;

public final class PathFixtures {

    private static final String READ_ONLY_MESSAGE = "read-only";
    private static final String NON_EMPTY_MESSAGE = "a probed node must not be empty";

    private PathFixtures() {
    }

    /**
     * Builds an ordered map from alternating keys and values.
     *
     * @param keysAndValues the String keys and their values, alternating; values may be null
     * @return a new mutable map in the given order
     * @throws IllegalArgumentException if the count is odd or a key is not a String
     */
    public static LinkedHashMap<String, Object> map(Object... keysAndValues) {
        if (keysAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("keys and values must come in pairs");
        }
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            if (!(keysAndValues[i] instanceof String)) {
                throw new IllegalArgumentException("key at " + i + " is not a String");
            }
            result.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return result;
    }

    /**
     * Builds a mutable list.
     *
     * @param items the elements, in order; may contain null
     * @return a new mutable list
     */
    static ArrayList<Object> list(Object... items) {
        ArrayList<Object> result = new ArrayList<>(items.length);
        Collections.addAll(result, items);
        return result;
    }

    /**
     * Copies a nested structure deeply into read-only maps and lists.
     *
     * @param node a map, a list or any other value
     * @return the read-only copy, or the value itself when it is neither a map nor a list
     */
    static Object frozen(Object node) {
        if (node instanceof Map) {
            LinkedHashMap<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) node).entrySet()) {
                copy.put((String) entry.getKey(), frozen(entry.getValue()));
            }
            return Collections.unmodifiableMap(copy);
        }
        if (node instanceof List) {
            ArrayList<Object> copy = new ArrayList<>();
            for (Object item : (List<?>) node) {
                copy.add(frozen(item));
            }
            return Collections.unmodifiableList(copy);
        }
        return node;
    }

    /**
     * Copies a nested structure deeply into mutable maps and lists.
     *
     * @param node a map, a list or any other value
     * @return the mutable copy, or the value itself when it is neither a map nor a list
     */
    static Object deepCopyOf(Object node) {
        if (node instanceof Map) {
            LinkedHashMap<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) node).entrySet()) {
                copy.put((String) entry.getKey(), deepCopyOf(entry.getValue()));
            }
            return copy;
        }
        if (node instanceof List) {
            ArrayList<Object> copy = new ArrayList<>();
            for (Object item : (List<?>) node) {
                copy.add(deepCopyOf(item));
            }
            return copy;
        }
        return node;
    }

    /**
     * Wraps a map in a read-only map that counts lookups.
     *
     * @param backing the map every call is forwarded to
     * @return the counting map
     */
    static CountingMap counting(Map<String, Object> backing) {
        return new CountingMap(backing);
    }

    /**
     * A read-only map that forwards to a backing map and counts {@code get}, {@code containsKey}
     * and {@code entrySet} calls. {@code size()} and {@code isEmpty()} forward without counting.
     */
    static final class CountingMap extends AbstractMap<String, Object> {

        private final Map<String, Object> backing;
        private int getCalls;
        private int containsKeyCalls;
        private int entrySetCalls;

        /**
         * Creates the counting map.
         *
         * @param backing the map every call is forwarded to
         */
        CountingMap(Map<String, Object> backing) {
            this.backing = backing;
        }

        @Override
        public Object get(Object key) {
            getCalls++;
            return backing.get(key);
        }

        @Override
        public boolean containsKey(Object key) {
            containsKeyCalls++;
            return backing.containsKey(key);
        }

        @Override
        public Set<Map.Entry<String, Object>> entrySet() {
            entrySetCalls++;
            return Collections.unmodifiableMap(backing).entrySet();
        }

        @Override
        public int size() {
            return backing.size();
        }

        @Override
        public boolean isEmpty() {
            return backing.isEmpty();
        }

        /**
         * Reports how often {@code get(Object)} ran.
         *
         * @return the call count
         */
        int getCalls() {
            return getCalls;
        }

        /**
         * Reports how often {@code containsKey(Object)} ran.
         *
         * @return the call count
         */
        int containsKeyCalls() {
            return containsKeyCalls;
        }

        /**
         * Reports how often {@code entrySet()} ran.
         *
         * @return the call count
         */
        int entrySetCalls() {
            return entrySetCalls;
        }
    }

    /** A leaf whose object methods fail, to prove the code under test never calls them. */
    static final class Exploding {

        @Override
        public String toString() {
            throw new IllegalStateException("must not be called");
        }

        @Override
        public boolean equals(Object other) {
            throw new IllegalStateException("must not be called");
        }

        @Override
        public int hashCode() {
            throw new IllegalStateException("must not be called");
        }
    }

    /** A plain object that is neither a map nor a list, used as a non-node leaf. */
    public static final class Plain {

        /** The label of the object. */
        final String name;

        /**
         * Creates the object.
         *
         * @param name the label of the object
         */
        public Plain(String name) {
            this.name = name;
        }
    }

    /**
     * Asserts that a map or list rejects every change with an unsupported-operation error that
     * carries the message {@code read-only}; any other value is ignored.
     *
     * @param node the value to probe
     */
    @SuppressWarnings("unchecked")
    public static void assertReadOnly(Object node) {
        if (node instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) node;
            assertRejected(() -> map.put("k", "v"));
            assertRejected(() -> map.remove("k"));
            assertRejected(() -> map.putAll(Collections.<String, Object>emptyMap()));
            assertRejected(map::clear);
            assertRejected(() -> map.putIfAbsent("k", "v"));
        } else if (node instanceof List) {
            List<Object> list = (List<Object>) node;
            assertRejected(() -> list.add("v"));
            assertRejected(() -> list.add(0, "v"));
            assertRejected(() -> list.set(0, "v"));
            assertRejected(() -> list.remove(0));
            assertRejected(() -> list.remove((Object) "v"));
            assertRejected(list::clear);
        }
    }

    /**
     * Asserts that a non-empty map or list rejects every change its type has. The node's own
     * changes throw an unsupported-operation error that carries the message {@code read-only}.
     * Its views throw an unsupported-operation error, with or without a message. Any other value
     * is ignored.
     *
     * @param node the value to probe; a map or a list must not be empty
     */
    @SuppressWarnings("unchecked")
    public static void assertFullyReadOnly(Object node) {
        if (node instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) node;
            assertFalse(map.isEmpty(), NON_EMPTY_MESSAGE);
            probeMap(map);
        } else if (node instanceof List) {
            List<Object> list = (List<Object>) node;
            assertFalse(list.isEmpty(), NON_EMPTY_MESSAGE);
            probeList(list);
        }
    }

    private static void probeMap(Map<String, Object> map) {
        String firstKey = map.keySet().iterator().next();
        assertRejected(() -> map.put("k", "v"));
        assertRejected(() -> map.remove("k"));
        assertRejected(() -> map.putAll(Collections.<String, Object>emptyMap()));
        assertRejected(map::clear);
        assertRejected(() -> map.putIfAbsent("k", "v"));
        assertRejected(() -> map.replaceAll((key, value) -> value));
        assertRejected(() -> map.merge("k", "v", (old, added) -> added));
        assertRejected(() -> map.compute("k", (key, value) -> "v"));
        assertViewRejected(() -> map.keySet().remove(firstKey));
        assertViewRejected(() -> map.values().clear());
        assertViewRejected(() -> map.entrySet().clear());
        assertViewRejected(() -> {
            Iterator<Map.Entry<String, Object>> entries = map.entrySet().iterator();
            entries.next();
            entries.remove();
        });
        assertViewRejected(() -> map.entrySet().iterator().next().setValue("v"));
    }

    private static void probeList(List<Object> list) {
        assertRejected(() -> list.add("v"));
        assertRejected(() -> list.add(0, "v"));
        assertRejected(() -> list.addAll(Collections.singletonList("v")));
        assertRejected(() -> list.set(0, "v"));
        assertRejected(() -> list.remove(0));
        assertRejected(() -> list.remove((Object) "v"));
        assertRejected(list::clear);
        assertRejected(() -> list.sort(null));
        assertRejected(() -> list.replaceAll(item -> item));
        assertRejected(() -> list.removeIf(item -> true));
        assertViewRejected(() -> list.subList(0, 1).clear());
        assertViewRejected(() -> {
            Iterator<Object> items = list.iterator();
            items.next();
            items.remove();
        });
        assertViewRejected(() -> {
            ListIterator<Object> items = list.listIterator();
            items.next();
            items.set("v");
        });
    }

    private static void assertRejected(Executable change) {
        UnsupportedOperationException thrown =
                assertThrows(UnsupportedOperationException.class, change);
        assertEquals(READ_ONLY_MESSAGE, thrown.getMessage());
    }

    private static void assertViewRejected(Executable change) {
        assertThrows(UnsupportedOperationException.class, change);
    }
}
