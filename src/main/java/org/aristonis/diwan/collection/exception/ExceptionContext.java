// --- about start ---
// desc: Builds the context map the exception classes of this package pass to their parent.
// outline: of (0 to 3 pairs)
// --- about end ---
package org.aristonis.diwan.collection.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/** Builds the context maps of the exception classes in this package. */
final class ExceptionContext {

    private ExceptionContext() {}

    /**
     * Builds an empty context map.
     *
     * @return an empty insertion-ordered map
     */
    static Map<String, Object> of() {
        return new LinkedHashMap<>();
    }

    /**
     * Builds an insertion-ordered context map of one entry.
     *
     * @param k1 the first key
     * @param v1 the first value
     * @return the context map
     */
    static Map<String, Object> of(String k1, Object v1) {
        Map<String, Object> context = of();
        context.put(k1, v1);
        return context;
    }

    /**
     * Builds an insertion-ordered context map of two entries.
     *
     * @param k1 the first key
     * @param v1 the first value
     * @param k2 the second key
     * @param v2 the second value
     * @return the context map
     */
    static Map<String, Object> of(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> context = of(k1, v1);
        context.put(k2, v2);
        return context;
    }

    /**
     * Builds an insertion-ordered context map of three entries.
     *
     * @param k1 the first key
     * @param v1 the first value
     * @param k2 the second key
     * @param v2 the second value
     * @param k3 the third key
     * @param v3 the third value
     * @return the context map
     */
    static Map<String, Object> of(String k1, Object v1, String k2, Object v2,
            String k3, Object v3) {
        Map<String, Object> context = of(k1, v1, k2, v2);
        context.put(k3, v3);
        return context;
    }
}
