// --- about start ---
// desc: The read-only list that EnumerableList.adopt returns: a view that reads from the list
//   handed over, iterated through the source's own iterator.
// outline: AdoptedEnumerableList, get, size, iterator, SourceIterator
// --- about end ---
package org.aristonis.diwan.collection.list;

import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import org.aristonis.diwan.collection.EnumerableList;

/**
 * The list returned by {@link EnumerableList#adopt(List)}: a read-only view that reads from the
 * list the caller handed over, without a copy. It is a different class from
 * {@link CopiedEnumerableList} so that {@link EnumerableList#of(List)} copies it.
 *
 * <p>Only {@link #iterator()} and a for-each loop are fail-fast: they run through the source's
 * own iterator, so a change to the source during the loop throws the source's
 * {@link java.util.ConcurrentModificationException}. {@code stream()}, {@code spliterator()},
 * {@code listIterator()} and {@code subList()} read by index and do not detect a change.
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

    /**
     * Returns an iterator over the source's own iterator, so a change to the source during the
     * loop makes the next step throw the source's
     * {@link java.util.ConcurrentModificationException}. Only this method and a for-each loop are
     * fail-fast; {@code stream()}, {@code spliterator()}, {@code listIterator()} and
     * {@code subList()} read by index. The iterator is read-only.
     *
     * @return a read-only iterator over the source
     */
    @Override
    public Iterator<T> iterator() {
        return new SourceIterator<>(elements.iterator());
    }

    private static final class SourceIterator<T> implements Iterator<T> {

        private final Iterator<T> source;

        SourceIterator(Iterator<T> source) {
            this.source = source;
        }

        @Override
        public boolean hasNext() {
            return source.hasNext();
        }

        @Override
        public T next() {
            return source.next();
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException(AbstractEnumerableList.READ_ONLY);
        }
    }
}
