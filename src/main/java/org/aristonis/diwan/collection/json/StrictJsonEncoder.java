// --- about start ---
// desc: The built-in JsonEncoder: a strict writer for a closed set of value types, compact or
//     pretty, with no state.
// outline: StrictJsonEncoder, encode, encodePretty, maxDepth
// --- about end ---
package org.aristonis.diwan.collection.json;

import org.aristonis.diwan.contracts.support.DiwanContractsJsonEncodingException;
import org.aristonis.diwan.contracts.support.JsonEncoder;

/**
 * Writes a value as JSON text and refuses anything outside a closed set of types.
 *
 * <p>The accepted values are {@code null}, {@link org.aristonis.diwan.contracts.support.Jsonable},
 * {@link org.aristonis.diwan.contracts.support.Arrayable}, {@link java.util.Map} with
 * {@code String} keys, {@link java.util.List}, {@link String}, {@link Boolean} and the numbers
 * {@code Byte}, {@code Short}, {@code Integer}, {@code Long}, {@code BigInteger},
 * {@code BigDecimal}, {@code Float} and {@code Double}. They are tested in that order, so a
 * {@code Jsonable} that is also a map writes its own text. The text of a {@code Jsonable} is
 * placed in the output unchanged and is never parsed. Any other type, including enums, sets,
 * arrays, characters and dates, ends in {@code JSON_UNSUPPORTED_TYPE}; a map key that is not a
 * string ends in {@code JSON_KEY_NOT_STRING}; the errors name the class, never the value.
 *
 * <p>A map is written in the order of its own iterator, so a {@code LinkedHashMap} keeps its
 * order and a map with keys {@code "0"}, {@code "1"} stays an object. The slash is not escaped,
 * and U+2028 and U+2029 are written as they are, so the text is not safe to put inside HTML or a
 * script block without more escaping.
 *
 * <p>The depth counts nested maps, lists and {@code Arrayable} values only, not
 * {@code Jsonable} text. The count is kept per thread and is shared by every instance, so a
 * nested call through another instance continues the same count and a self-referencing
 * collection ends in {@code JSON_TOO_DEEP}. The class has no fields, so one instance is
 * thread-safe and can be shared. An exception thrown by a user {@code toJson} or {@code toMap}
 * passes through unchanged.
 */
public final class StrictJsonEncoder implements JsonEncoder {

    /** Creates an encoder; instances are interchangeable. */
    public StrictJsonEncoder() {
    }

    /**
     * Writes a value as compact JSON, with no whitespace.
     *
     * @param value the value to write; may be {@code null}, which gives {@code null}
     * @return the JSON text, never {@code null}
     * @throws DiwanContractsJsonEncodingException if the value, or a value inside it, cannot be
     *     written
     */
    @Override
    public String encode(Object value) {
        return write(value, false);
    }

    /**
     * Writes a value as JSON indented by two spaces per level, with no trailing newline.
     *
     * @param value the value to write; may be {@code null}, which gives {@code null}
     * @return the JSON text, never {@code null}
     * @throws DiwanContractsJsonEncodingException if the value, or a value inside it, cannot be
     *     written
     */
    @Override
    public String encodePretty(Object value) {
        return write(value, true);
    }

    /**
     * Returns the deepest nesting this encoder writes.
     *
     * @return {@link JsonEncoder#DEFAULT_MAX_DEPTH}
     */
    @Override
    public int maxDepth() {
        return DEFAULT_MAX_DEPTH;
    }

    private String write(Object value, boolean isPretty) {
        StringBuilder out = new StringBuilder();
        new JsonWriter(this, out, new JsonLayout(isPretty)).writeValue(value);
        return out.toString();
    }
}
