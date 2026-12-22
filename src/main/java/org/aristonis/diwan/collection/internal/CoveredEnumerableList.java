// --- about start ---
// desc: Read-only cover over a list that copies nothing and covers each nested map or list when
//   it is read.
// outline: get, size, iterator, listIterator, source, Indexed, CoveredIterator
// --- about end ---
package org.aristonis.diwan.collection.internal;

import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.RandomAccess;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;

/**
 * A read-only list that reads through to a source list and hands out every nested map or list
 * behind a read-only cover.
 *
 * <p>The class itself is not {@link RandomAccess}, because the source may be a linked list.
 * {@link Indexed} covers a source that is {@link RandomAccess}. Both iterators run on the list
 * iterators of the source.
 */
public class CoveredEnumerableList extends AbstractEnumerableList<Object> {

    private static final String READ_ONLY = "read-only";

    private final List<?> source;

    /**
     * Creates a cover over a list.
     *
     * @param source the list to read through to
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public CoveredEnumerableList(List<?> source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Returns the element at an index, covered when it is a map or a list.
     *
     * @param index the index of the element
     * @return the element
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public Object get(int index) {
        return Covers.cover(source.get(index));
    }

    /**
     * Returns the number of elements.
     *
     * @return the size of the source
     */
    @Override
    public int size() {
        return source.size();
    }

    /**
     * Returns a read-only iterator over the elements.
     *
     * @return the iterator
     */
    @Override
    public Iterator<Object> iterator() {
        return new CoveredIterator(source.listIterator());
    }

    /**
     * Returns a read-only list iterator that starts at an index.
     *
     * @param index the index of the first element to return
     * @return the list iterator
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public ListIterator<Object> listIterator(int index) {
        return new CoveredIterator(source.listIterator(index));
    }

    List<?> source() {
        return source;
    }

    /** The cover of a source that is {@link RandomAccess}. */
    static final class Indexed extends CoveredEnumerableList implements RandomAccess {

        Indexed(List<?> source) {
            super(source);
        }
    }

    /** A list iterator of the source with covered elements and no changes. */
    private static final class CoveredIterator implements ListIterator<Object> {

        private final ListIterator<?> items;

        CoveredIterator(ListIterator<?> items) {
            this.items = items;
        }

        @Override
        public boolean hasNext() {
            return items.hasNext();
        }

        @Override
        public Object next() {
            return Covers.cover(items.next());
        }

        @Override
        public boolean hasPrevious() {
            return items.hasPrevious();
        }

        @Override
        public Object previous() {
            return Covers.cover(items.previous());
        }

        @Override
        public int nextIndex() {
            return items.nextIndex();
        }

        @Override
        public int previousIndex() {
            return items.previousIndex();
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException(READ_ONLY);
        }

        @Override
        public void set(Object element) {
            throw new UnsupportedOperationException(READ_ONLY);
        }

        @Override
        public void add(Object element) {
            throw new UnsupportedOperationException(READ_ONLY);
        }
    }
}
