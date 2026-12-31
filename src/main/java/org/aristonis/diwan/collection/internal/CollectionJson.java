// --- about start ---
// desc: Shared JSON entry points of the collection types: the built-in writer and the null check
//     that runs before any element is read.
// outline: BUILT_IN, compact, pretty
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.Objects;
import org.aristonis.diwan.collection.json.StrictJsonEncoder;
import org.aristonis.diwan.contracts.support.JsonEncoder;

/**
 * Writes a read-only view of a collection with an encoder, after checking the encoder.
 *
 * <p>The view is never the collection itself, because a collection is {@code Jsonable} and
 * would call back into the encoder without end.
 */
public final class CollectionJson {

    /** The writer used by the {@code toJson()} and {@code toPrettyJson()} members. */
    public static final StrictJsonEncoder BUILT_IN = new StrictJsonEncoder();

    private CollectionJson() {
    }

    /**
     * Writes the view as compact JSON.
     *
     * @param view the read-only view of the collection
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}
     */
    public static String compact(Object view, JsonEncoder encoder) {
        Objects.requireNonNull(encoder, "encoder");
        return encoder.encode(view);
    }

    /**
     * Writes the view as indented JSON.
     *
     * @param view the read-only view of the collection
     * @param encoder the encoder that writes the text
     * @return the text the encoder returns
     * @throws NullPointerException if {@code encoder} is {@code null}
     */
    public static String pretty(Object view, JsonEncoder encoder) {
        Objects.requireNonNull(encoder, "encoder");
        return encoder.encodePretty(view);
    }
}
