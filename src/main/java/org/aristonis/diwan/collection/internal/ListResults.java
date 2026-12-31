// --- about start ---
// desc: Picks the result builder and the sameness key for a source list, shared by every helper.
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.List;
import java.util.function.Function;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullCallbackResultException;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.ListBridge;

/**
 * Picks the result builder and the sameness key for a source list, so the helpers share one
 * test for a list that carries the subclass hooks.
 */
final class ListResults {

    private ListResults() {
    }

    /**
     * Returns the source as a hooked list when it carries the subclass hooks.
     *
     * @param source the list the operation ran on
     * @param <T> element type
     * @return the source cast to {@link AbstractEnumerableList}, or {@code null} for a plain list
     */
    private static <T> AbstractEnumerableList<T> hookedOrNull(List<T> source) {
        if (!(source instanceof AbstractEnumerableList)) {
            return null;
        }
        return (AbstractEnumerableList<T>) source;
    }

    /**
     * Builds the result of an operation that keeps elements of the source.
     *
     * @param source the list the operation ran on
     * @param elements the working list holding the result elements in order; the plain path
     *     keeps it as the result, so the caller must not use it again
     * @param member the name of the running operation, used in the error
     * @param <T> element type
     * @return the result built by {@code newList} for a subclass of
     *     {@link AbstractEnumerableList}, otherwise a plain read-only list
     * @throws DiwanCollectionsNullCallbackResultException if {@code newList} returns {@code null}
     */
    static <T> EnumerableList<T> keep(List<T> source, List<T> elements, String member) {
        AbstractEnumerableList<T> hooked = hookedOrNull(source);
        if (hooked == null) {
            return ListBridge.keeping(elements);
        }
        EnumerableList<T> result = ListBridge.newListOf(hooked, elements);
        if (result == null) {
            throw new DiwanCollectionsNullCallbackResultException(member, "newList");
        }
        return result;
    }

    /**
     * Returns the function that gives the key deciding whether two elements are the same.
     *
     * @param source the list the operation ran on
     * @param <T> element type
     * @return a function calling {@code sameness} for a subclass of
     *     {@link AbstractEnumerableList}, falling back to the element when the key is
     *     {@code null}; otherwise the identity function
     */
    static <T> Function<Object, Object> samenessOf(List<T> source) {
        AbstractEnumerableList<T> hooked = hookedOrNull(source);
        if (hooked == null) {
            return Function.identity();
        }
        return element -> {
            Object key = ListBridge.samenessOf(hooked, element);
            return key == null ? element : key;
        };
    }
}
