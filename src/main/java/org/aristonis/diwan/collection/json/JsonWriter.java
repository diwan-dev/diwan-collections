// --- about start ---
// desc: One walk over one value for StrictJsonEncoder: type dispatch, container recursion, map
//     key check and raw Jsonable text.
// outline: JsonWriter, writeValue, writeJsonable, writeArrayable, writeMap, writeList, writeKey
// --- about end ---
package org.aristonis.diwan.collection.json;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonKeyNotStringException;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonUnsupportedTypeException;

/**
 * Writes one value as JSON text into one buffer, for one call of {@link StrictJsonEncoder}.
 *
 * <p>The value is tested in a fixed order: {@code null}, {@link Jsonable}, {@link Arrayable},
 * {@link Map}, {@link List}, {@link String}, {@link Boolean}, {@link Number}; any other type is
 * refused. Text from a {@code Jsonable} is appended as it is and never parsed. Only maps, lists
 * and the maps of {@code Arrayable} values count as a depth level. One instance serves one call
 * and is not thread-safe.
 */
final class JsonWriter {

    private final StrictJsonEncoder encoder;
    private final StringBuilder out;
    private final JsonLayout layout;

    /**
     * Creates a writer for one call.
     *
     * @param encoder the encoder handed to nested {@code Jsonable} values and asked for the depth
     *     limit
     * @param out     the buffer the text is appended to
     * @param layout  the whitespace of this call
     */
    JsonWriter(StrictJsonEncoder encoder, StringBuilder out, JsonLayout layout) {
        this.encoder = encoder;
        this.out = out;
        this.layout = layout;
    }

    /**
     * Appends the JSON text of a value.
     *
     * @param value the value to write; may be {@code null}
     * @throws DiwanContractsJsonEncodingException if the value, or a value inside it, cannot be
     *     written
     */
    void writeValue(Object value) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof Jsonable) {
            writeJsonable((Jsonable) value);
        } else if (value instanceof Arrayable) {
            writeArrayable((Arrayable<?, ?>) value);
        } else if (value instanceof Map) {
            writeMap((Map<?, ?>) value);
        } else if (value instanceof List) {
            writeList((List<?>) value);
        } else if (value instanceof String) {
            JsonStrings.write(out, (String) value);
        } else if (value instanceof Boolean) {
            out.append(((Boolean) value).booleanValue() ? "true" : "false");
        } else if (value instanceof Number) {
            JsonNumberText.write(out, (Number) value);
        } else {
            throw new DiwanContractsJsonUnsupportedTypeException(value.getClass());
        }
    }

    /**
     * Appends the text a {@code Jsonable} returns, unchanged and not counted as a level.
     *
     * @param value the value to write
     * @throws DiwanContractsJsonUnsupportedTypeException if the text is {@code null}
     */
    void writeJsonable(Jsonable value) {
        String text = value.toJson(encoder);
        if (text == null) {
            throw new DiwanContractsJsonUnsupportedTypeException(value.getClass());
        }
        out.append(text);
    }

    /**
     * Appends the map of an {@code Arrayable} as an object, counted as one level.
     *
     * @param value the value to write
     * @throws DiwanContractsJsonUnsupportedTypeException if {@code toMap()} returns {@code null}
     */
    void writeArrayable(Arrayable<?, ?> value) {
        Map<?, ?> map = value.toMap();
        if (map == null) {
            throw new DiwanContractsJsonUnsupportedTypeException(value.getClass());
        }
        writeMap(map);
    }

    /**
     * Appends a map as an object, in the order of its entry iterator, counted as one level.
     *
     * @param map the map to write
     * @throws DiwanContractsJsonEncodingException if a key is {@code null} or not a string, or the
     *     depth limit is passed
     */
    void writeMap(Map<?, ?> map) {
        JsonDepth.enter(encoder.maxDepth());
        try {
            layout.openObject(out);
            Iterator<? extends Map.Entry<?, ?>> entries = map.entrySet().iterator();
            boolean isFirst = true;
            while (entries.hasNext()) {
                Map.Entry<?, ?> entry = entries.next();
                layout.beforeItem(out, isFirst);
                writeKey(entry.getKey());
                layout.afterKey(out);
                writeValue(entry.getValue());
                isFirst = false;
            }
            layout.close(out, isFirst, '}');
        } finally {
            JsonDepth.leave();
        }
    }

    /**
     * Appends a list as an array, in the order of its iterator, counted as one level.
     *
     * @param list the list to write
     * @throws DiwanContractsJsonEncodingException if the depth limit is passed or an element cannot
     *     be written
     */
    void writeList(List<?> list) {
        JsonDepth.enter(encoder.maxDepth());
        try {
            layout.openArray(out);
            Iterator<?> items = list.iterator();
            boolean isFirst = true;
            while (items.hasNext()) {
                layout.beforeItem(out, isFirst);
                writeValue(items.next());
                isFirst = false;
            }
            layout.close(out, isFirst, ']');
        } finally {
            JsonDepth.leave();
        }
    }

    /**
     * Appends an object key as a string.
     *
     * @param key the map key
     * @throws DiwanContractsJsonKeyNotStringException if the key is {@code null} or not
     *     a {@code String}
     */
    void writeKey(Object key) {
        if (key == null) {
            throw new DiwanContractsJsonKeyNotStringException();
        }
        if (!(key instanceof String)) {
            throw new DiwanContractsJsonKeyNotStringException(key.getClass());
        }
        JsonStrings.write(out, (String) key);
    }
}
