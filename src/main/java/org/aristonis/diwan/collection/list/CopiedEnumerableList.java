// --- about start ---
// desc: The library's own read-only list: the copy that EnumerableList.of returns and the
//   result of an operation that keeps elements.
// --- about end ---
package org.aristonis.diwan.collection.list;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import org.aristonis.diwan.collection.EnumerableList;

/**
 * The library's own read-only list: the copy that {@link EnumerableList#of(List)} returns and
 * the result of an operation that keeps elements.
 *
 * @param <T> the element type
 */
final class CopiedEnumerableList<T> extends AbstractEnumerableList<T> implements RandomAccess {

    private final List<? extends T> elements;

    /**
     * Copies the given elements.
     *
     * @param source the elements to copy
     * @throws NullPointerException if {@code source} is {@code null}
     */
    CopiedEnumerableList(List<? extends T> source) {
        this(source, true);
    }

    /**
     * Wraps a fresh list the library just built, without a copy.
     *
     * @param fresh the working list; the caller must not use it again
     * @param <T> the element type
     * @return a list that reads from {@code fresh}
     * @throws NullPointerException if {@code fresh} is {@code null}
     */
    static <T> CopiedEnumerableList<T> keeping(List<T> fresh) {
        return new CopiedEnumerableList<>(fresh, false);
    }

    private CopiedEnumerableList(List<? extends T> elements, boolean copy) {
        Objects.requireNonNull(elements, "elements");
        this.elements = copy ? new ArrayList<T>(elements) : elements;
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
