// --- about start ---
// desc: Last-n buffer iterator of the lazy chain: reads the whole parent, then yields the last
//   n elements in order.
// outline: LazyLastN.lastOf, LazyLastN (iterator class), advance
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import java.util.LinkedList;

/**
 * Yields the last elements of a parent iterator, the lazy form of a negative {@code take} or
 * {@code skip} count.
 *
 * <p>The first pull reads the whole parent, so the source is closed through the parent's own end
 * of pass before the first element comes out. The buffer grows one element at a time and never
 * holds more than the count; it is never sized from the count, so a huge count over a short
 * source allocates nothing large. An endless parent never finishes the first pull. The buffer
 * is a linked list because {@code null} is a normal element and an {@code ArrayDeque} refuses
 * it.
 *
 * @param <T> the element type
 */
final class LazyLastN<T> extends PullIterator<T> {

    private final PullIterator<T> parent;
    private final long count;
    private final LinkedList<T> buffer = new LinkedList<>();
    private boolean isFilled;

    private LazyLastN(PullIterator<T> parent, PassGuard guard, long count) {
        super(guard);
        this.parent = parent;
        this.count = count;
    }

    /**
     * Opens the last-n iterator over a parent.
     *
     * @param parent the iterator to read to its end on the first pull
     * @param guard  the guard of the pass
     * @param count  the most elements to keep, computed by the caller as {@code -(long) n} so
     *               {@code Integer.MIN_VALUE} does not overflow; at least 1
     * @param <T>    the element type
     * @return the iterator over the last {@code count} elements of the parent, in order
     */
    static <T> PullIterator<T> lastOf(PullIterator<T> parent, PassGuard guard, long count) {
        return new LazyLastN<>(parent, guard, count);
    }

    @Override
    boolean advance() {
        if (!isFilled) {
            fill();
            isFilled = true;
        }
        if (buffer.isEmpty()) {
            return false;
        }
        setNext(buffer.removeFirst());
        return true;
    }

    private void fill() {
        while (parent.hasNext()) {
            T element = parent.next();
            if (buffer.size() >= count) {
                buffer.removeFirst();
            }
            buffer.addLast(element);
        }
    }
}
