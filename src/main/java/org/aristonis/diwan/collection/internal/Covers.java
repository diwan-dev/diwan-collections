// --- about start ---
// desc: The one rule for read-only covers: which values get a cover and how to reach the node
//   under one.
// outline: cover, unwrap
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.List;
import java.util.Map;
import java.util.RandomAccess;

/** Puts read-only covers on maps and lists and takes them off again. */
public final class Covers {

    private Covers() {
    }

    /**
     * Returns a value as seen through a read-only cover.
     *
     * @param value any value, may be {@code null}
     * @return a new cover for a map or a list, the value itself when it is already a cover or is
     *     neither a map nor a list
     */
    public static Object cover(Object value) {
        if (value instanceof CoveredEnumerableMap<?> || value instanceof CoveredEnumerableList) {
            return value;
        }
        if (value instanceof Map<?, ?> map) {
            return new CoveredEnumerableMap<>(map);
        }
        if (value instanceof List<?> list) {
            return list instanceof RandomAccess
                    ? new CoveredEnumerableList.Indexed(list)
                    : new CoveredEnumerableList(list);
        }
        return value;
    }

    /**
     * Returns the node under a cover. Every nested read makes a new cover, so code that tells
     * nodes apart by identity has to compare what this returns.
     *
     * @param value any value, may be {@code null}
     * @return the covered map or list, or the value itself when it is not a cover
     */
    public static Object unwrap(Object value) {
        if (value instanceof CoveredEnumerableMap<?> map) {
            return map.source();
        }
        if (value instanceof CoveredEnumerableList list) {
            return list.source();
        }
        return value;
    }
}
