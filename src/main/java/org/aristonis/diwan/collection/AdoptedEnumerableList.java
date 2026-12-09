// --- about start ---
// desc: The read-only list that EnumerableList.adopt returns: a view that reads from the list
//   handed over.
// --- about end ---
package org.aristonis.diwan.collection;

import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;

/**
 * The list returned by {@link EnumerableList#adopt(List)}: a read-only view that reads from the
 * list the caller handed over, without a copy. It is a different class from
 * {@link CopiedEnumerableList} so that {@link EnumerableList#of(List)} copies it.
 *
 * @param <T> the element type
 */
final class AdoptedEnumerableList<T> extends AbstractEnumerableList<T> implements RandomAccess {

    private final List<T> elements;

    /**
     * Wraps the given list without copying it.
     *
     * @param elements the list handed over
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    AdoptedEnumerableList(List<T> elements) {
        Objects.requireNonNull(elements, "elements");
        this.elements = elements;
    }

    @Override
    public T get(int index) {
        return elements.get(index);
    }

    @Override
    public int size() {
        return elements.size();
    }
}
