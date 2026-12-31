// --- about start ---
// desc: Jsonable and Arrayable doubles and deep list and map builders for the JSON tests.
// outline: RecordingJsonable, recordingJsonable, jsonableWithText, nullTextJsonable,
//   throwingJsonable, nullMapArrayable, throwingArrayable, deepList, deepMap
// --- about end ---
package org.aristonis.diwan.collection.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.JsonEncoder;

/**
 * Test doubles and builders shared by the JSON tests. Tests call the factories and never
 * construct the helpers directly.
 */
final class JsonFixtures {

    /** The value at the bottom of every deep list or map. */
    private static final Integer LEAF = 1;

    /** The key used at every level of a deep map. */
    private static final String LEVEL_KEY = "k";

    private JsonFixtures() {
    }

    /**
     * A Jsonable that keeps the encoder it was handed and returns a fixed text.
     */
    static final class RecordingJsonable implements Jsonable {

        private final String text;
        private JsonEncoder received;

        private RecordingJsonable(String text) {
            this.text = text;
        }

        /**
         * Returns the fixed text.
         *
         * @return the fixed text
         */
        @Override
        public String toJson() {
            return text;
        }

        /**
         * Keeps the encoder and returns the fixed text.
         *
         * @param encoder the encoder that is writing this object; never null
         * @return the fixed text
         * @throws NullPointerException if {@code encoder} is {@code null}
         */
        @Override
        public String toJson(JsonEncoder encoder) {
            this.received = Objects.requireNonNull(encoder, "encoder");
            return text;
        }

        /**
         * Returns the encoder passed to the last {@code toJson(JsonEncoder)} call.
         *
         * @return the encoder, or {@code null} when no encoder was passed yet
         */
        JsonEncoder receivedEncoder() {
            return received;
        }
    }

    /**
     * Creates a Jsonable that records the encoder it is handed and returns the given text.
     *
     * @param text the text returned by both {@code toJson} methods
     * @return a new recording Jsonable
     */
    static RecordingJsonable recordingJsonable(String text) {
        return new RecordingJsonable(text);
    }

    /**
     * Creates a Jsonable that returns the given text from {@code toJson()}.
     *
     * @param text the text returned by {@code toJson()}
     * @return a new Jsonable
     */
    static Jsonable jsonableWithText(String text) {
        return () -> text;
    }

    /**
     * Creates a Jsonable whose {@code toJson()} returns {@code null}.
     *
     * @return a new Jsonable that returns null
     */
    static Jsonable nullTextJsonable() {
        return () -> null;
    }

    /**
     * Creates a Jsonable whose {@code toJson()} throws the given exception.
     *
     * @param failure the exception thrown on every call
     * @return a new Jsonable that throws {@code failure}
     */
    static Jsonable throwingJsonable(RuntimeException failure) {
        return () -> {
            throw failure;
        };
    }

    /**
     * Creates an Arrayable whose {@code toMap()} returns {@code null}.
     *
     * @param <K> the key type
     * @param <V> the value type
     * @return a new Arrayable that returns null
     */
    static <K, V> Arrayable<K, V> nullMapArrayable() {
        return () -> null;
    }

    /**
     * Creates an Arrayable whose {@code toMap()} throws the given exception.
     *
     * @param failure the exception thrown on every call
     * @param <K>     the key type
     * @param <V>     the value type
     * @return a new Arrayable that throws {@code failure}
     */
    static <K, V> Arrayable<K, V> throwingArrayable(RuntimeException failure) {
        return () -> {
            throw failure;
        };
    }

    /**
     * Builds a list nested the given number of levels, with a leaf value at the bottom.
     *
     * <p>The outermost list is level one, so {@code deepList(1)} is {@code [1]}. The nesting is
     * built in a loop, so a large level count does not overflow the stack.
     *
     * @param levels the number of nested lists, at least one
     * @return the outermost list
     * @throws IllegalArgumentException if {@code levels} is less than one
     */
    static List<Object> deepList(int levels) {
        requireAtLeastOneLevel(levels);
        List<Object> outer = new ArrayList<>();
        List<Object> current = outer;
        for (int level = 1; level < levels; level++) {
            List<Object> inner = new ArrayList<>();
            current.add(inner);
            current = inner;
        }
        current.add(LEAF);
        return outer;
    }

    /**
     * Builds a map nested the given number of levels, with a leaf value at the bottom.
     *
     * <p>The outermost map is level one, so {@code deepMap(1)} is {@code {"k":1}}. Each level
     * stores the next one under the key {@code "k"}. The nesting is built in a loop, so a large
     * level count does not overflow the stack.
     *
     * @param levels the number of nested maps, at least one
     * @return the outermost map
     * @throws IllegalArgumentException if {@code levels} is less than one
     */
    static Map<String, Object> deepMap(int levels) {
        requireAtLeastOneLevel(levels);
        Map<String, Object> outer = new LinkedHashMap<>();
        Map<String, Object> current = outer;
        for (int level = 1; level < levels; level++) {
            Map<String, Object> inner = new LinkedHashMap<>();
            current.put(LEVEL_KEY, inner);
            current = inner;
        }
        current.put(LEVEL_KEY, LEAF);
        return outer;
    }

    private static void requireAtLeastOneLevel(int levels) {
        if (levels < 1) {
            throw new IllegalArgumentException("levels must be at least 1");
        }
    }
}
